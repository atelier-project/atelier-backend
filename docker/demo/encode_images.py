from pathlib import Path
from concurrent.futures import ThreadPoolExecutor
from PIL import Image, ImageOps

ROOT = Path(__file__).resolve().parent / "images"


def encode(path):
    with Image.open(path) as original:
        image = ImageOps.exif_transpose(original)
        profile = path.relative_to(ROOT).parts[0] == "user"
        if profile:
            image = ImageOps.fit(image, (512, 512), method=Image.Resampling.LANCZOS)
        else:
            image.thumbnail((1920, 1920), Image.Resampling.LANCZOS)
        image.save(ROOT / "webp" / (path.stem + ".webp"), quality=85 if profile else 90)


if __name__ == "__main__":
    (ROOT / "webp").mkdir(exist_ok=True)
    with ThreadPoolExecutor(max_workers=4) as pool:
        list(pool.map(encode, sorted(ROOT.rglob("*.png"))))
