"""Build the checked-in catalog-v2 seed. Run after encode_images.py."""
from pathlib import Path
from random import Random
import bcrypt
import re

ROOT = Path(__file__).resolve().parent
SEED = ROOT / "seed"
SEED.mkdir(exist_ok=True)
rng = Random(20261222)
# Each position is an art_NNN. Values reference the author of art_2_NNN.
AUTHORS = [
    61, 2, 23, 12, 69, 16, 66, 14, 22, 47,
    43, 51, 66, 11, 26, 19, 29, 7, 56, 25,
    27, 33, 41, 48, 53, 58, 67, 4, 52, 50,
    69, 31, 51, 49, 9, 40, 29, 66, 15, 37,
    61, 16, 51, 64, 23, 35, 65, 45, 32, 1,
    63, 65, 32, 70, 56, 70, 37, 41, 38, 21,
    23, 48, 60, 26, 56, 6, 41, 13, 68, 68,
]


class Age(int):
    pass


def quote(value):
    if isinstance(value, Age):
        return f"DATE_SUB(@seed_time, INTERVAL {value} MINUTE)"

    if value is None:
        return "NULL"
    if isinstance(value, int):
        return str(value)
    return "'" + value.replace("'", "''") + "'"


def insert(table, columns, rows):
    values = [f"({','.join(map(quote, row))})" for row in rows]
    return f"INSERT INTO {table} ({columns}) VALUES\n" + ",\n".join(values) + ";\n"


def write(name, sql):
    (SEED / name).write_text(sql, encoding="utf8", newline="\n")


def read_art(prefix):
    path = ROOT / "images/art" / f"atelier_mock_data_{prefix}001_{prefix}070.md"
    rows = {}
    for line in path.read_text(encoding="utf-8-sig").splitlines():
        if not line.startswith("| art_"):
            continue
        key, *fields = [s.strip() for s in line.strip().strip("|").split("|")]
        if key in rows or not all(fields):
            raise ValueError(line)
        rows[key] = fields
    keys = [f"{prefix}{i:03}" for i in range(1, 71)]
    if set(keys) != rows.keys():
        raise ValueError(f"Missing or unexpected IDs in {path}")
    return [(key, *rows[key]) for key in keys]


manifest = []


def image(key):
    path = ROOT / "images/webp" / (key + ".webp")
    size = path.stat().st_size
    if not 0 < size <= 10485760:
        raise ValueError(path)
    target = "catalog-v2-" + path.name
    manifest.append(f"{path.name} {target} {size}")
    return target, size


first = read_art("art_")
second = read_art("art_2_")
authors = {name: -21000-i for i, (_, name, *_) in enumerate(second, 1)}
if len(authors) != 70 or not all(re.fullmatch(r"[a-z0-9_.]{3,26}", n) for n in authors):
    raise ValueError("Check author IDs")
people = list(authors.values())
names = "지민 서준 지윤 현우 민서 예린 하진 시온 수빈 유진 다인 준호 은채 윤서".split()
members = []
for i, (nick, uid) in enumerate(authors.items()):
    profile = image(f"user_{i+1:03}")[0] if i < 40 else None
    name = "김이박최정"[i // 14] + names[i % 14]
    password = bcrypt.hashpw(b"Atelier1234", bcrypt.gensalt(10, prefix=b"2a")).decode()
    members.append((uid, nick, nick+"@demo.invalid", f"0100000{i+1:04}", password, name,
                    f"{1988+i%18}-{1+i%12:02}-{1+i%27:02}", profile, 160+i))
write("01-members.sql", insert("member",
      "id,nickname,email,phone,password,name,birth_date,profile_image_path,created_at,updated_at",
      [(*row[:-1], Age(row[-1]*1440), Age(row[-1]*1440)) for row in members]))

remarks = [
    "‘{}’라는 제목이랑 분위기가 잘 어울려요.", "{} 작업 과정도 궁금해요!",
    "한참 들여다보게 되는 그림이네요.", "시선이 자연스럽게 이어져요.",
    "처음 구상할 때 스케치도 해 두셨나요?", "저도 이런 소재에 도전해 보고 싶어요.",
    "가까이서 보니 더 재미있어요.", "이 장면을 고른 이유가 궁금해요.",
    "작은 부분까지 신경 쓰신 게 느껴져요.", "완성까지 얼마나 걸리셨나요?",
    "다음 그림도 기대하고 있어요!", "이 구도로 연작을 그려도 멋질 것 같아요.",
    "‘{}’ 덕분에 오늘 그림 그릴 힘을 얻었어요.", "어떤 크기로 작업하셨어요?",
    "멀리서 볼 때랑 느낌이 달라요.", "명암을 잡는 과정이 궁금하네요.",
    "여백을 쓰는 방식이 인상적이에요.", "전체적인 균형이 편안하네요.",
    "작품 설명까지 읽으니 새롭게 보여요.", "그림에 담긴 이야기가 좋아요.",
]
works = [(key, second[n-1][1], *fields) for (key, *fields), n in zip(first, AUTHORS, strict=True)] + second
rng.shuffle(works)
posts, files, comments, likes, reactions = [], [], [], [], []
for index, (key, nick, title, genre, body) in enumerate(works):
    pid = -31000-index
    uid = authors[nick]
    elapsed = Age(30 + index * 950 + rng.randrange(900))
    # New, popular, quiet and regular works have different engagement ranges.
    distribution = ((6, 45, 0, 5, 0, 2) if index < 14 else
                    (500, 3000, 40, 65, 10, 18) if index % 9 == 0 else
                    (15, 100, 0, 8, 0, 3) if index % 4 == 0 else
                    (60, 500, 5, 29, 2, 8))
    lo, hi, a, b, c, d = distribution
    posts.append((pid, uid, title, genre, body, rng.randint(lo, hi), elapsed, elapsed))
    target, size = image(key)
    files.append((uid, "GENERAL_POST_IMAGE", pid, key+".webp", target, "image/webp", size, 0, elapsed, elapsed))
    readers = [m for m in people if m != uid]
    for reader in rng.sample(readers, rng.randint(a, b)):
        at = Age(rng.randrange(elapsed))
        likes.append((pid, reader, at, at))
    count = rng.randint(c, d)
    for reader, remark in zip(rng.sample(readers, count), rng.sample(remarks, count)):
        cid = -41000-len(comments)
        at = Age(rng.randrange(1, elapsed))
        comments.append((cid, pid, reader, remark.format(title), at, at))
        for voter in rng.sample([m for m in people if m != reader], rng.choice([0, 0, 1, 1, 2, 3])):
            vote = Age(rng.randrange(at))
            reactions.append((cid, voter, vote, vote))

write("02-posts.sql", insert("general_post", "id,member_id,title,genre,content,view_count,created_at,updated_at", posts))
write("03-upload-files.sql", insert("upload_file",
      "member_id,target_type,target_id,original_name,stored_path,content_type,file_size,sort_order,created_at,updated_at", files))
write("04-comments.sql", insert("comment", "id,general_post_id,member_id,content,created_at,updated_at", comments))
write("05-likes.sql", insert("general_post_like", "general_post_id,member_id,created_at,updated_at", likes)
      + insert("comment_like", "comment_id,member_id,created_at,updated_at", reactions))

studios = ["saturday", "urban"]
gallery = [(studios[i % 2], p[0], i//2+1) for i,p in enumerate(posts[:40])]
joins = {(studio, posts[i][1]) for i,(studio, _, _) in enumerate(gallery)}
for studio in studios:
    joins.update((studio, m) for m in rng.sample(people, 28))
community = insert("studio_member", "studio_id,member_id,joined_at",
                   [(s,m,Age(120*1440)) for s,m in sorted(joins)])
community += insert("studio_work", "studio_id,post_id,sort_order", gallery)
community += insert("exhibition_work", "exhibition_id,post_id,sort_order",
                    [("light", p[0], i+1) for i,p in enumerate(sorted(posts,key=lambda p:-p[5])[:24])])
entries = []
for contest in ["weekly", "monthly", "contest"]:
    seen = set()
    for p in posts:
        if p[1] not in seen:
            entries.append((contest, p[0], Age(0)))
            seen.add(p[1])
        if len(seen) == 9:
            break
community += insert("contest_entry", "contest_id,post_id,created_at", entries)
community += insert("studio_message", "studio_id,member_id,content,created_at",
                    [(studio, uid, msg, Age(150-i*10)) for studio in studios
                     for i,(uid,msg) in enumerate(zip([m for s,m in sorted(joins) if s == studio],
                     ["이번 모임 주제는 빛과 그림자예요.", "저는 연필이랑 스케치북 가져갈게요!", "완성작은 갤러리에 올려주세요."]))])
write("06-community.sql", community)
(ROOT / "images.txt").write_text("\n".join(manifest)+"\n", encoding="ascii", newline="\n")
print("members, posts, images, comments, likes, reactions, joins:", len(members), len(posts),
      len(manifest), len(comments), len(likes), len(reactions), len(joins))
