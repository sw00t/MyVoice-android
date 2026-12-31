"""Score a fixed public speech sample. Only aggregate counts are printed."""
import hashlib
import json
import sys
from io import BytesIO
from pathlib import Path

import numpy as np
import onnxruntime as ort
import pyarrow.parquet as pq
import soundfile as sf
from pywhispercpp.model import Model
from rapidfuzz.distance import Levenshtein
from whisper_normalizer.english import EnglishTextNormalizer

NANO = "cohere-transcribe-2-nano.int8.onnx"
FUTO = "voice-input-english-244.bin"
HASHES = {
    NANO: "74a9968c0c22901cf722f6ed9db641baa3e9023f4b00e04a88fee9fb99823524",
    FUTO: "58fbe949992dafed917590d58bc12ca577b08b9957f0b3e0d7ee71b64bed3aa8",
    "clean.parquet": "7113aa4c3cf963fb54697145719a7725f984c8836d1c494a554cbb9f1a017df0",
    "other.parquet": "38e0c86a8104585c577badd707ca4331e20fa2c645f46180af0b7bcdecff9249",
}


def sample(path):
    """Take the first utterance per speaker in the pinned file's original order."""
    seen = set()
    for batch in pq.ParquetFile(path).iter_batches(80):
        for row in batch.to_pylist():
            if row["speaker_id"] in seen:
                continue
            seen.add(row["speaker_id"])
            audio, rate = sf.read(BytesIO(row["audio"]["bytes"]), dtype="float32")
            if rate != 16000 or audio.ndim != 1 or not 320 <= audio.size <= 560000:
                raise ValueError("Unexpected clip format or duration")
            yield audio, row["text"]


def nano_decoder(path):
    opts = ort.SessionOptions()
    opts.intra_op_num_threads = 3
    opts.inter_op_num_threads = 1
    session = ort.InferenceSession(str(path), opts, providers=["CPUExecutionProvider"])
    tokenizer = json.loads(session.get_modelmeta().custom_metadata_map["tokenizer"])
    vocab = tokenizer["model"]["vocab"]
    special = {x["id"] for x in tokenizer["added_tokens"] if x["special"]}
    pieces = {i: word for word, i in vocab.items() if i not in special}
    tokens = ["▁", "<|startofcontext|>", "<|startoftranscript|>",
              "<|pnc|>", "<|verbatim|>", "<|unklang|>"]
    prompt = np.array([[vocab[t] for t in tokens]], dtype=np.int64)

    def decode(audio):
        ids = session.run(["token_ids"], {"audio": audio[None, :], "prompt": prompt})[0]
        result = bytearray()
        for token in ids:
            piece = pieces.get(token, "")
            if len(piece) == 6 and piece.startswith("<0x") and piece.endswith(">"):
                result.append(int(piece[3:5], 16))
            else:
                result.extend(piece.replace("▁", " ").encode())
        return result.decode(errors="replace").strip()

    return decode


def report(label, rows):
    words, nano, futo = np.sum(rows, axis=0)
    print(f"{label} ({len(rows)} clips, {words} words)  "
          f"Nano {nano} errors ({nano/words:.2%})  FUTO {futo} errors ({futo/words:.2%})")


def main(folder):
    for name, expected in HASHES.items():
        with (folder / name).open("rb") as stream:
            if hashlib.file_digest(stream, "sha256").hexdigest() != expected:
                raise ValueError(f"Checksum mismatch for {name}")
    nano = nano_decoder(folder / NANO)
    futo = Model(str((folder / FUTO).absolute()), n_threads=4, context_params={"use_gpu": False},
                 language="en", print_progress=False, no_context=True)
    normalize = EnglishTextNormalizer(compat="whisper")
    combined = []
    for split, expected in [("clean", 40), ("other", 33)]:
        rows = []
        for audio, reference in sample(folder / f"{split}.parquet"):
            words = normalize(reference).split()
            text = " ".join(segment.text for segment in futo.transcribe(audio))
            predictions = [nano(audio), text]
            errors = [Levenshtein.distance(words, normalize(x).split()) for x in predictions]
            rows.append([len(words), *errors])
            if len(rows) % 10 == 0:
                print(f"{split} {len(rows)}/{expected}", flush=True)
        if len(rows) != expected:
            raise ValueError("Unexpected sample count")
        report(split, rows)
        combined.extend(rows)
    report("Combined", combined)


if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit("Usage: python compare_wer.py INPUT_DIRECTORY")
    main(Path(sys.argv[1]))
