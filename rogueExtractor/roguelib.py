import sys
import py7zr
import shutil
import tempfile
import argparse
from pathlib import Path

# This is a python script that handles large tasks and a few common variables for the rogue installer. The main script handles UI.
# devnote: rewrite the script with less sys.exit forces, and rewrite it in a modular way to make it function well with the UI.

baseDir = Path(__file__).parent
homeDir = Path.home()
debugLevel = 0

if getattr(sys, 'frozen', False):
    baseDir = Path(sys.executable).parent

def main():
    argparser = argparse.ArgumentParser(prog="roguelib")
    argparser.add_argument("--makeBundle", "-mb", action="store_true", help="Builds a compressed bundle with 7z.")
    arguments = argparser.parse_args()
    print("Roguelib initialized. Arguments: " + str(arguments))
    abort = input("Enter anything to abort the installation, 1 to proceed.")
    if abort != "1":
        print("Aborting...")
        sys.exit(0)
    else:
        print("Proceeding...")
    if arguments.makeBundle:
        makeBundle()
        pass


def extractAndEliminate(bundlePath):
    pass


def makeBundle():
    bundleOut = Path(baseDir/"Rogue Bundle.bundol")
    bundlePath = Path(baseDir/"Bundle")
    if bundleOut.exists():
        print(f"{bundleOut} already exists. Aborting.")
        sys.exit(1)
    if bundlePath.exists():
        print("Making a compressed bundle...")
        with tempfile.TemporaryDirectory(dir=baseDir) as tmp:
            tempArchive = Path(baseDir/tmp/"Rogue Bundle.7z")
            with py7zr.SevenZipFile(tempArchive, "w") as archive:
                archive.writeall(bundlePath)
            print("Compression finished. Renaming and moving bytes...")
            with open(tempArchive, "rb") as f:
                data = f.read()
            header = data[:32]
            body = data[32:]
            with open(bundleOut, "wb") as f:
                f.write(body)
                f.write(header)
            print(f"Bytes moved! Rogue Bundle.bundol is in: {bundleOut}")
    else:
        print("Bundle directory missing. Make sure that there is a directory named 'Bundle' next to the script.")
        print("Aborting.")
        sys.exit(1)

# Returns a formatted string that points to assets/resources.
def getResourcePath(relativePath):
    # Checks if this is running as an executable or a plain py file
    if getattr(sys, 'frozen', False):
        basePath = Path(sys._MEIPASS)
    else:
        basePath = Path(__file__).parent

    path = basePath /"resources"/ relativePath
    if not path.exists():
        print(f"Resource fetch failed! Missing resource: {relativePath}")
        raise FileNotFoundError
    else:
        return path

# Lets people install rogue via the terminal by calling roguelib.
if __name__ == "__main__":
    print("DISCLAIMER : This wasn't called by rogueinstaller.py, so the UI won't manage this script.")
    main()