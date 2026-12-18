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
# devNote: don't forget to fix the bundle paths.
# What are you? AN IDIOT SANDWICH, CHEF.

baseDir = Path(__file__).parent
homeDir = Path.home()
debugLevel = 0
localInstall = True
OS = platform.system()
clientDir = homeDir / "Rogue Client"
aliasDir = homeDir/"Applications"

#Arguments
argparser = argparse.ArgumentParser(prog="roguelib")
argparser.add_argument("--makeBundle", "-mb", action="store_true", help="Builds a compressed bundle with 7z.")
argparser.add_argument("--globalInstall", "-gi", action="store_true", help="Installs Rogue Client globally.")
arguments = argparser.parse_args()

if arguments.globalInstall:
    localInstall = False

if OS == "Windows":
    if localInstall:
        localAppData = Path(os.environ["LOCALAPPDATA"])
        appData = Path(os.environ["APPDATA"])
        clientDir = localAppData / "Programs" / "Rogue Client"
        aliasDir = appData / "Microsoft" / "Windows" / "Start Menu" / "Programs"
    else:
        programFiles = Path(os.environ["PROGRAMFILES"])
        programData = Path(os.environ["PROGRAMDATA"])
        clientDir = programFiles / "Rogue Client"
        aliasDir = programData / "Microsoft" / "Windows" / "Start Menu" / "Programs"
if OS == "Linux":
    if localInstall:
        clientDir = homeDir / ".local/share/Rogue Client"
        aliasDir = homeDir / ".local/share/applications"
    else:
        clientDir = Path("/usr") / "share" / "Rogue Client"
        aliasDir = Path("/usr") / "share" / "applications"
if OS == "Darwin":
    if localInstall:
        clientDir = homeDir / "Applications" / "Rogue Client"
        aliasDir = homeDir / "Applications"
    else:
        clientDir = Path("/Applications") / "Rogue Client"
        aliasDir = Path("/Applications")

if getattr(sys, 'frozen', False):
    baseDir = Path(sys.executable).parent

# devNote: don't forget to test all of these processes seperately.

def main():
    print("Roguelib initialized. Arguments: " + str(arguments))
    abort = input("Enter anything to abort the script, 1 to proceed.\n")
    if abort != "1":
        print("Aborting...")
        sys.exit(0)
    else:
        print("Proceeding...")
    if arguments.makeBundle:
        makeBundle()
        return
    extractAndEliminate(Path(baseDir/"Rogue Bundle.bundol"), Path(baseDir))
    linkAliases(baseDir/"Rogue Bundle.bundol")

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

def linkAliases(bundlePath):
    pass

def makeBundle():
    bundleFolders = ["libs"]
    bundleFiles = ["RogueClient.jar", "rogue_launch.png", "Rogue Client.desktop", "Rogue Client.lnk"]
    bundleOut = baseDir/"Rogue Bundle.bundol"
    bundlePath = baseDir/"Bundle"
    if bundleOut.exists():
        print(f"{bundleOut} already exists. Aborting.")
        sys.exit(0)
    if bundlePath.is_dir():
        # Check for required files and folders
        for folder in bundleFolders:
            if not (bundlePath/ folder).exists():
                print(f"{folder} folder is missing! For the installer to unbundle and install the bundle, having the folder {folder} is optimal.")
        for file in bundleFiles:
            if not (bundlePath/ file).exists():
                if file == "RogueClient.jar":
                    print("The bundle folder doesn't have the required jar file! Aborting.")
                    sys.exit(0)
                else:
                    print(f"File {file} missing! For the installer to unbundle and install the bundle, having the file {file} is optimal")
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
        sys.exit(0)

# Returns a formatted string that points to assets/resources.
def getResourcePath(relativePath):
    # Checks if this is running as an executable or a plain py file
    if getattr(sys, 'frozen', False):
        basePath = Path(getattr(sys, "_MEIPASS"))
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