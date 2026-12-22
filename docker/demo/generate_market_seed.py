"""Generate catalog-v3 SQL and images from the supplied impressionism ZIP and catalog-v2 works."""
from pathlib import Path
from zipfile import ZipFile
from io import BytesIO
import re
import sys
from PIL import Image, ImageOps

ROOT = Path(__file__).resolve().parent
IMAGES = ROOT / "images/webp"
NEW = [
    ("푸른 골목의 저녁", "좁은 계단을 따라 남은 저녁빛과 창문 불빛을 그렸습니다.", "community", None, 23),
    ("바람이 지나간 밀밭", "밀밭의 물결과 하늘의 두터운 붓결이 만나는 순간을 담았습니다.", "auction", 240000, 66),
    ("초록 주전자와 가지", "오렌지색 천 위의 초록 주전자와 보랏빛 가지를 대비시켰습니다.", "sale", 95000, 56),
    ("해 질 무렵의 간이역", "선로가 사라지는 방향으로 저녁빛을 따라가 봤습니다.", "sale", 135000, 23),
    ("돌담 너머의 나무", "돌담과 뒤틀린 나무의 윤곽을 짧은 붓자국으로 표현했습니다.", "community", None, 66),
    ("수면 위의 버드나무", "물가에 내려앉은 연녹색과 흐릿한 반영을 그렸습니다.", "community", None, 49),
    ("비 그친 테라스", "젖은 테라스에 비친 빛과 꽃장식의 색을 겹쳤습니다.", "sale", 155000, 28),
    ("꽃이 번지는 오솔길", "정원의 좁은 길을 따라 서로 다른 꽃빛이 번지는 장면을 담았습니다.", "auction", 195000, 40),
    ("안개 속 작은 부두", "부두와 배를 감싸는 안개 사이로 올라오는 햇빛을 그렸습니다.", "auction", 270000, 65),
    ("창가에 놓인 살구", "얇은 커튼 사이로 들어온 빛이 과일과 식탁에 남긴 색을 살폈습니다.", "community", None, 54),
]
# Prices follow the source metadata's difficulty groups. Curated exceptions reflect composition and detail.
EXISTING = {
    3: 18000, 6: 24000, 10: 29000, 12: 22000, 16: 35000, 20: 38000,
    23: 75000, 27: 89000, 30: 68000, 33: 62000, 36: 57000, 42: 105000,
    44: 85000, 45: 110000, 46: 96000, 48: 125000, 50: 130000, 53: 145000,
    56: 165000, 58: 152000, 62: 185000, 65: 210000, 67: 230000, 70: 255000,
}
AUCTION = {23, 27, 44, 45, 48, 50, 53, 56, 58, 65, 67, 70}


def quote(value):
    return "'" + value.replace("'", "''") + "'"


def main(archive):
    with ZipFile(archive) as source:
        for i in range(1, 11):
            name = f"impression_{i:03}"
            with Image.open(BytesIO(source.read(name + ".png"))) as image:
                image = ImageOps.exif_transpose(image)
                image.thumbnail((1920, 1920), Image.Resampling.LANCZOS)
                image.save(IMAGES / (name + ".webp"), quality=90)

    sql = ["SET SESSION sql_mode = 'STRICT_TRANS_TABLES,NO_BACKSLASH_ESCAPES,NO_ENGINE_SUBSTITUTION';",
           "START TRANSACTION;", "SET @now = NOW();",
           "INSERT INTO atelier_demo_version VALUES ('catalog-v3', @now);"]
    manifest = []
    def file_row(pid, author, name):
        source = name + ".webp"
        target = f"catalog-v3-{name}.webp"
        size = (IMAGES / source).stat().st_size
        manifest.append(f"{source} {target} {size}")
        sql.append("INSERT INTO upload_file (member_id,target_type,target_id,original_name,stored_path,"
                   "content_type,file_size,sort_order,created_at,updated_at) VALUES "
                   f"({author},'GENERAL_POST_IMAGE',{pid},'{source}','{target}','image/webp',{size},0,@now,@now);")

    def listing(pid, kind, price, index):
        if kind == "community":
            return
        end = f"DATE_ADD(@now, INTERVAL {36+index*7} HOUR)" if kind == "auction" else "NULL"
        buy = str((price * 16 // 10000) * 1000) if kind == "auction" and index % 2 == 0 else "NULL"
        sql.append(f"INSERT INTO market_listing VALUES ({pid},'{kind}',{price},{buy},{end});")

    for i, (title, body, kind, price, author) in enumerate(NEW, 1):
        pid = -51000-i
        sql.append("INSERT INTO general_post (id,member_id,title,genre,content,view_count,created_at,updated_at) VALUES "
                   f"({pid},{-21000-author},{quote(title)},'인상주의 회화',{quote(body)},{i*13},@now,@now);")
        file_row(pid, -21000-author, f"impression_{i:03}")
        listing(pid, kind, price, i)

    metadata = next((ROOT / "images/art").glob("*art_2_001*.md")).read_text(encoding="utf-8-sig").splitlines()
    works = {}
    for line in metadata:
        if line.startswith("| art_2_"):
            key, author, title, genre, body = map(str.strip, line.strip().strip("|").split("|"))
            works[key] = (title, genre, body)
    owners = {
        name: int(member)
        for member, name in re.findall(r"\((-\d+),'GENERAL_POST_IMAGE',-\d+,'(art_2_\d+).webp'",
                                       (ROOT / "seed/03-upload-files.sql").read_text(encoding="utf8"))
    }
    for index, (number, price) in enumerate(EXISTING.items(), 1):
        key = f"art_2_{number:03}"
        author = owners[key]
        title, genre, body = map(quote, works[key])
        pid = -51100-index
        sql.append("INSERT INTO general_post (id,member_id,title,genre,content,view_count,created_at,updated_at) VALUES "
                   f"({pid},{author},{title},{genre},{body},{index*11},DATE_SUB(@now, INTERVAL {index} HOUR),@now);")
        file_row(pid, author, key)
        listing(pid, "auction" if number in AUCTION else "sale", price, index)

    (ROOT / "market-v3.sql").write_text("\n".join(sql + ["COMMIT;", ""]), encoding="utf8", newline="\n")
    (ROOT / "images-v3.txt").write_text("\n".join(manifest) + "\n", encoding="ascii", newline="\n")


if __name__ == "__main__":
    main(sys.argv[1])
