import os
import sys
import py7zr
import shutil
import tempfile
import argparse
import platform
import subprocess
from pathlib import Path

# This is a python script that handles large tasks and a few common variables for the rogue installer. The main script handles UI. This script is supposed to work on Linux, Windows, and macOS.
# devNote: rewrite the script with less sys.exit forces, and rewrite it in a modular way to make it function well with the UI.
# devNote: please don't be stupid, farlax- look at all of the possible file write errors that can happen and create compromises. look at all the error possibilities and fix em.
# devNote: don't forget to add comments explaining the code
# devNote: don't forget to fix the bundle paths.
# What are you? AN IDIOT SANDWICH, CHEF.
# Move all of baseDir operations into another folder?

baseDir = Path(__file__).parent
homeDir = Path.home()
debugLevel = 0
localInstall = True
OS = platform.system()
clientDir = homeDir / "Rogue Client"
aliasDir = homeDir / "Applications"

# Arguments
if __name__ == "__main__":
    argparser = argparse.ArgumentParser(prog="roguelib")
    argparser.add_argument("--makeBundle", "-mb", action="store_true", help="Builds a compressed bundle with 7z.")
    argparser.add_argument("--globalInstall", "-gi", action="store_true", help="Installs Rogue Client globally.")
    arguments = argparser.parse_args()

    if arguments.globalInstall:
        localInstall = False

# OS Path logic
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
        clientDir = homeDir / ".local" / "share" / "Rogue Client"
        aliasDir = homeDir / ".local" / "share" / "applications"
    else:
        clientDir = Path("/opt") / "Rogue Client"
        aliasDir = Path("/usr") / "local" / "share" / "applications"
if OS == "Darwin":
    if localInstall:
        clientDir = homeDir / "Applications" / "Rogue Client"
        aliasDir = homeDir / "Applications"
    else:
        clientDir = Path("/Applications") / "Rogue Client"
        aliasDir = Path("/Applications")

if getattr(sys, 'frozen', False):
    baseDir = Path(sys.executable).parent


def main():
    if OS == "Darwin":
        print("MacOS isn't officially supported. Proceeding anyway.")
    print("Roguelib initialized. Arguments: " + str(arguments))
    abort = input("Enter anything to abort the script, 1 to proceed.\n")
    if abort != "1":
        print("Aborting.")
        sys.exit(0)
    else:
        print("Continuing...")
    if arguments.makeBundle:
        makeBundle()
        return
    extractBundle()
    if not localInstall: elevatePermissions()
    deployRogue()


def extractBundle():
    outPath = Path(homeDir / ".roguetmp")
    bundlePath = homeDir / ".roguetmp" / "Rogue Bundle.bundol"
    if not outPath.is_dir(): os.mkdir(outPath)
    if Path(outPath / "Rogue Bundle").is_dir():
        print("An extracted bundle exists. Assuming elevation just went through, resuming with linking.")
        return
    if bundlePath.is_dir():
        size = bundlePath.stat().st_size
        with tempfile.TemporaryDirectory(dir=baseDir) as tmp:
            zipDest = Path(tmp) / "Rogue Bundle.7z"
            with open(bundlePath, "rb") as bundle, open(zipDest, "wb") as out:
                bundle.seek(size - 32)
                header = bundle.read(32)
                out.write(header)
                bundle.seek(0)
                remaining = size - 32
                while remaining > 0:
                    chunk = bundle.read(min(1024*1024, remaining))
                    if not chunk:
                        break
                    out.write(chunk)
                    remaining -= len(chunk)
            with py7zr.SevenZipFile(zipDest) as archive:
                archive.extractall(outPath)
    else:
        print("The bundle's missing, and the extraction can't continue. Aborting.")
        sys.exit(0)


def deployRogue():
    extractedBundle = homeDir/ ".roguetmp" / "Rogue Bundle"
    jar = extractedBundle / "RogueClient.jar"
    icon = extractedBundle / "rogue_launch.png"
    clientJar = clientDir / "RogueClient.jar"
    clientIcon = clientDir / "rogue_launch.png"
    java = "javaw" #getJava()
    sep = os.pathsep
    classPath = sep.join([
        str(clientJar),
        str(clientDir / "libs" / "*")
    ])
    launchCmd = [java, "-cp", classPath , "com.rogueclient.Main"]
    if not extractedBundle.exists():
        print("The bundle's missing, the extraction cannot continue. Aborting.")
        sys.exit(0)
    if not jar.exists():
        print("The required RogueClient.jar missing! Aborting.")
        sys.exit(0)
    clientDir.mkdir(parents=True, exist_ok=True)
    Path(clientDir/"libs").mkdir(exist_ok=True)
    shutil.copy(jar, clientDir)
    shutil.copy(icon, clientDir)
    shutil.copytree(Path(extractedBundle / "libs"), Path(clientDir/"libs"), dirs_exist_ok=True)
    createShortcut(launchCmd, clientIcon)
    os.remove(homeDir / ".roguetmp")

def getJava():
    # javaFindCmd = "/usr/libexec/java_home -V" - macos
    candidates = set()
    if OS == "Windows":
        if shutil.which("javaw"):
            candidates.add(shutil.which("javaw"))
        return candidates
    if OS == "Linux":
        if shutil.which("java"):
            candidates.add(shutil.which("java"))
        return candidates
    if OS == "Darwin":
        candidates.add(subprocess.run(["/usr/libexec/java_home -V"]))
        return candidates
    else:
        print("Unknown OS!")
        sys.exit(0)

def createShortcut(cmd, icon):
    if OS == "Windows":
        return
    if OS == "Darwin":
        return
    if OS == "Linux":
        return

def makeBundle():
    bundleFolders = ["libs"]
    bundleFiles = ["RogueClient.jar", "rogue_launch.png"]
    bundleOut = baseDir / "Rogue Bundle.bundol"
    bundleFolder = baseDir / "Rogue Bundle"
    if bundleOut.exists():
        print("An output bundle already exists. Remove it before building another. Aborting.")
        sys.exit(0)
    if bundleFolder.is_dir():
        for folder in bundleFolders:
            if not (bundleFolder / folder).exists():
                print(f"The bundle is missing the optional {folder} folder.")
        for file in bundleFiles:
            if not (bundleFolder / file).exists():
                if file == "RogueClient.jar":
                    print("RogueClient.jar is required to build the bundle. It's missing. Aborting.")
                    sys.exit(0)
                else:
                    print(f"The bundle is missing the optional {file} file.")
        print("Making the compressed bundle...")
        with tempfile.TemporaryDirectory(dir=baseDir) as tmp:
            tempArchive = Path(tmp) / "Rogue Bundle.7z"
            with py7zr.SevenZipFile(tempArchive, "w") as archive:
                archive.writeall(bundleFolder, arcname="Rogue Bundle")
            print("Compression finished, writing the final bundle file.")
            with open(tempArchive, "rb") as src, open(bundleOut, "wb") as dist:
                header = src.read(32)
                shutil.copyfileobj(src, dist)
                dist.write(header)
            print(f"Bundle created: {bundleOut}")
    else:
        print(
            "Bundle directory missing. Place a bundle directory beside this script before building. \n Aborting."
        )
        sys.exit(0)

def elevatePermissions():
    print("Attempting to elevate permissions...")
    if OS == "Windows" or os.geteuid() == 0:
        print("Already elevated.")
        return
    print("Elevating...")
    if getattr(sys, 'frozen', True):
        cmd = [sys.executable, os.path.abspath(sys.argv[0]), *sys.argv[1:]]
        os.execvp("sudo",["sudo",*cmd])
    else:
        cmd = [sys.executable, *sys.argv[1:]]
        os.execvp("sudo",["sudo",*cmd])

# Returns a formatted string that points to assets/resources.
def getResourcePath(relativePath):
    # Checks if this is running as an executable or a plain py file
    if getattr(sys, 'frozen', False):
        basePath = Path(getattr(sys, "_MEIPASS"))
    else:
        basePath = Path(__file__).parent

    path = basePath / "resources" / relativePath
    if not path.exists():
        raise FileNotFoundError(f"Resource fetch failed! Missing resource: {relativePath}")
    else:
        return path

# Lets people install rogue via the terminal by calling roguelib.
if __name__ == "__main__":
    print("DISCLAIMER : This wasn't called by rogueinstaller.py, so the UI won't manage this script.")
    main()
