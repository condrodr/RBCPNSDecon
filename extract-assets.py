import shutil
import sys
from pathlib import Path
from zipfile import ZipFile


def extract_assets(apk: Path, destination: Path) -> None:
    destination = destination.resolve()
    with ZipFile(apk) as archive:
        required = {"assets/catalog.json", "assets/images.json", "assets/catatan-belajar.json"}
        if not required.issubset(archive.namelist()):
            raise ValueError("Gunakan APK RBDecon v2.5 yang berisi aset offline.")
        for entry in archive.infolist():
            if entry.is_dir() or not entry.filename.startswith("assets/"):
                continue
            target = (destination / entry.filename.removeprefix("assets/")).resolve()
            if not target.is_relative_to(destination):
                raise ValueError("Nama aset berada di luar folder build.")
            target.parent.mkdir(parents=True, exist_ok=True)
            with archive.open(entry) as source, target.open("wb") as output:
                shutil.copyfileobj(source, output)


if __name__ == "__main__":
    extract_assets(Path(sys.argv[1]), Path(sys.argv[2]))
