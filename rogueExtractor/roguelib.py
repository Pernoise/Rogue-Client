import os
import sys
import py7zr
import shutil
import tempfile
import argparse
import platform
from pathlib import Path

# This is a python script that handles large tasks and a few common variables for the rogue installer. The main script handles UI. This script is supposed to work on Linux, Windows, and macOS.
# devNote: rewrite the script with less sys.exit forces, and rewrite it in a modular way to make it function well with the UI.
# devNote: please don't be stupid, farlax- look at all of the possible file write errors that can happen and create compromises. look at all the error possibilities and fix em.
# devNote: don't forget to add comments explaining the code
# What are you? AN IDIOT SANDWICH, CHEF.

baseDir = Path(__file__).parent
homeDir = Path.home()
debugLevel = 0
OS = platform.system()

# Init variables
if platform.system() == "Darwin":
    OS = "MacOS"
if getattr(sys, 'frozen', False):
    baseDir = Path(sys.executable).parent

# devNote: don't forget to test all of these processes seperately.

def main():
    argparser = argparse.ArgumentParser(prog="roguelib")
    argparser.add_argument("--makeBundle", "-mb", action="store_true", help="Builds a compressed bundle with 7z.")
    arguments = argparser.parse_args()
    print("Roguelib initialized. Arguments: " + str(arguments))
    if arguments.makeBundle:
        makeBundle()
        return
    abort = input("Enter anything to abort the installation, 1 to proceed.\n")
    if abort != "1":
        print("Aborting...")
        sys.exit(0)
    else:
        print("Proceeding...")
    extractAndEliminate(Path(baseDir/"Rogue Bundle.bundol"), Path(baseDir))

def extractAndEliminate(bundlePath, outPath):
    size = bundlePath.stat().st_size
    with tempfile.TemporaryDirectory(dir=baseDir) as tmp:
        zipDest = Path(tmp) / "Rogue Bundle.7z"
        with open(bundlePath, "rb") as bundle, open(zipDest, "wb") as out:
            bundle.seek(size-32)
            header = bundle.read(32)
            out.write(header)
            bundle.seek(0)
            remaining = size-32
            while remaining > 0:
                chunk = bundle.read(min(1024*1024, remaining))
                if not chunk:
                    break
                out.write(chunk)
                remaining -= len(chunk)
        with py7zr.SevenZipFile(zipDest) as archive:
            archive.extractall(outPath)
    os.remove(bundlePath)

def linkAliases(bundlePath, globalInstall = False):
    linuxLocalApps = homeDir/".local"/"share"/"applications"
    osxLocalApps = homeDir/"Applications"
    windowsLocalApps = Path(os.environ.get("LOCALAPPDATA")) / "Programs"
    pass

def makeBundle():
    bundleOut = baseDir/"Rogue Bundle.bundol"
    bundlePath = baseDir/"Bundle"
    if bundleOut.exists():
        print(f"{bundleOut} already exists. Aborting.")
        sys.exit(1)
    if bundlePath.is_dir():
        print("Making a compressed bundle...")
        with tempfile.TemporaryDirectory(dir=baseDir) as tmp:
            tempArchive = Path(tmp) / "Rogue Bundle.7z"
            with py7zr.SevenZipFile(tempArchive, "w") as archive:
                archive.writeall(bundlePath, arcname="Rogue Bundle")
            print("Compression finished. Renaming and moving bytes...")
            with open(tempArchive, "rb") as src, open(bundleOut, "wb") as dist:
                header = src.read(32)
                shutil.copyfileobj(src, dist)
                dist.write(header)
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
        raise FileNotFoundError(f"Resource fetch failed! Missing resource: {relativePath}")
    else:
        return path

# Lets people install rogue via the terminal by calling roguelib.
if __name__ == "__main__":
    print("DISCLAIMER : This wasn't called by rogueinstaller.py, so the UI won't manage this script.")
    main()