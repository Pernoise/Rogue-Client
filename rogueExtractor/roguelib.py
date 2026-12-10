import sys
import py7zr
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

def Download():
    pass

def extractAndEliminate(bundlePath):
    pass

def Link():
    pass

def makeBundle():
    if Path(baseDir/"Rogue Bundle.bundol").exists():
        print("'Rogue Bundle.bundol' already exists. Aborting.")
        sys.exit(1)
    if Path(baseDir/"Bundle").exists():
        print("Making a compressed bundle...")
        with tempfile.TemporaryDirectory() as tmp:
            with py7zr.SevenZipFile(Path(baseDir/tmp/"Rogue Bundle.7z"), "w") as archive:
                archive.writeall(Path(baseDir/"Bundle"))
            print("Compression finished. Renaming and moving bytes...")
            with open(Path(baseDir/tmp/"Rogue Bundle.7z"), "rb") as f:
                data = f.read()
            header = data[:32]
            body = data[32:]
            with open(Path(baseDir/"Rogue Bundle.bundol"), "wb") as f:
                f.write(body)
                f.write(header)
            print("Bytes moved! Rogue Bundle.bundol is in:" + str(Path(baseDir/"Rogue Bundle.bundol")))
    else:
        print("Bundle directory missing. Make sure that there is a directory named 'Bundle'.")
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