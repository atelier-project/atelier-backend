"""Read-only smoke check for a freshly installed catalog-v2 on localhost."""
from concurrent.futures import ThreadPoolExecutor
import json
from pathlib import Path
from urllib.request import urlopen

BASE = "http://127.0.0.1:8080"
ROOT = Path(__file__).resolve().parent


def get(path):
    with urlopen(BASE + path, timeout=10) as response:
        return json.load(response)


def check_image(pair):
    url, filename = pair
    assert url.startswith(BASE + "/")
    with urlopen(url, timeout=10) as response:
        assert response.headers.get_content_type() == "image/webp", url
        assert response.read() == (ROOT / "images/webp" / filename).read_bytes(), url


def main():
    expected = {}
    for path in (ROOT / "images/art").glob("*.md"):
        for line in path.read_text(encoding="utf-8-sig").splitlines():
            if line.startswith("| art_"):
                key, *author, title, genre, body = map(str.strip, line.strip().strip("|").split("|"))
                expected[key + ".webp"] = (title, genre, body, author)
    assert len(expected) == 140
    images = {}
    authors = set()
    count = 0
    page = 0
    while True:
        result = get(f"/posts?size=100&format=screen&page={page}")
        for post in result["content"]:
            if not -31139 <= int(post["id"]) <= -31000:
                continue
            author = post["author"]
            authors.add(author["name"])
            if author["avatarUrl"]:
                images[author["avatarUrl"]] = f"user_{-21000-int(author['id']):03}.webp"
            assert len(post["images"]) == 1
            images[post["images"][0]] = None
            count += 1
        if not result["hasNext"]:
            break
        page += 1
    assert (count, len(authors), len(images)) == (140, 70, 180)
    for page in range(page + 1):
        for row in get(f"/posts?size=100&page={page}")["content"]:
            if not -31139 <= row["id"] <= -31000:
                continue
            photo, = row["images"]
            title, genre, body, author = expected.pop(photo["name"])
            assert (row["title"], row["genre"], row["description"]) == (title, genre, body)
            assert not author or row["nickname"] == author[0]
            images[BASE + photo["url"]] = photo["name"]
    assert not expected and len(images) == 180
    with ThreadPoolExecutor(max_workers=4) as pool:
        list(pool.map(check_image, images.items()))
    print("Verified 140 posts, 70 authors and 180 image responses.")


if __name__ == "__main__":
    main()
