#!/usr/bin/env python3
"""
MYRA AI ULTRA - GitHub uploader for Termux.

Run:  python app.py

- Asks for your GitHub token with hidden input. The token is never printed, never saved
  to disk, and never written into .git/config. It reaches git only through environment
  variables for the single push command.
- Creates the repository on your account if it does not exist yet.
- Commits this project and pushes it to the main branch.
- Refuses to push files that look like secrets (keystores, local.properties, .env).

Standard library only. Needs: pkg install git python
"""
import base64
import getpass
import json
import os
import re
import shutil
import subprocess
import sys
import urllib.error
import urllib.request

API = "https://api.github.com"
HERE = os.path.dirname(os.path.abspath(__file__))
DEFAULT_REPO = "MYRA-AI-ULTRA"
SECRET_PATTERNS = [
    re.compile(r"(^|/)local\.properties$"),
    re.compile(r"(^|/)\.env$"),
    re.compile(r"\.(jks|keystore|p12|pem|key)$"),
    re.compile(r"(^|/)google-services\.json$"),
]


def die(message):
    print(f"\n[!] {message}")
    sys.exit(1)


def github(method, path, token, body=None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(API + path, data=data, method=method)
    req.add_header("Authorization", f"Bearer {token}")
    req.add_header("Accept", "application/vnd.github+json")
    req.add_header("X-GitHub-Api-Version", "2022-11-28")
    req.add_header("User-Agent", "myra-ai-ultra-uploader")
    if data is not None:
        req.add_header("Content-Type", "application/json")
    try:
        with urllib.request.urlopen(req, timeout=30) as resp:
            raw = resp.read()
            return resp.status, (json.loads(raw) if raw else {})
    except urllib.error.HTTPError as err:
        try:
            payload = json.loads(err.read() or b"{}")
        except json.JSONDecodeError:
            payload = {}
        return err.code, payload
    except urllib.error.URLError as err:
        die(f"Network error: {err.reason}. Internet connection check karein.")


def config_env(pairs):
    """Passes git config through environment variables (git 2.31+). Nothing is written to disk."""
    env = {"GIT_CONFIG_COUNT": str(len(pairs))}
    for i, (key, value) in enumerate(pairs):
        env[f"GIT_CONFIG_KEY_{i}"] = key
        env[f"GIT_CONFIG_VALUE_{i}"] = value
    return env


# Android shared storage is owned by a different uid, so git reports "dubious ownership".
# "*" here applies only to this script's git commands. The global config is not changed.
SAFE_PAIRS = [("safe.directory", "*")]


def git(args, pairs=(), extra_env=None, check=True):
    env = os.environ.copy()
    env.update(config_env(SAFE_PAIRS + list(pairs)))
    if extra_env:
        env.update(extra_env)
    result = subprocess.run(
        ["git"] + args, cwd=HERE, env=env, text=True, capture_output=True
    )
    if check and result.returncode != 0:
        # Never echo auth headers: only git's own message is shown.
        die(f"git {args[0]} fail hua:\n{result.stderr.strip()}")
    return result


def staged_secret_files():
    listing = git(["diff", "--cached", "--name-only"]).stdout.splitlines()
    return [f for f in listing if any(p.search(f) for p in SECRET_PATTERNS)]


def main():
    print("MYRA AI ULTRA - GitHub uploader\n")

    if shutil.which("git") is None:
        die("git installed nahi hai. Run: pkg install git")

    token = getpass.getpass("GitHub token paste karein (hidden, Enter): ").strip()
    if not token:
        die("Token khali hai.")

    status, user = github("GET", "/user", token)
    if status != 200:
        die(f"Token check fail (HTTP {status}). Token sahi hai ya expired? Repo + Contents write access chahiye.")
    login = user["login"]
    print(f"[ok] GitHub user: {login}")

    repo = input(f"Repository naam [{DEFAULT_REPO}]: ").strip() or DEFAULT_REPO
    if not re.fullmatch(r"[A-Za-z0-9._-]{1,100}", repo):
        die("Repository naam me sirf letters, numbers, . _ - allowed hain.")
    private = input("Private repository banayein? (y/N): ").strip().lower() == "y"

    status, _ = github("GET", f"/repos/{login}/{repo}", token)
    if status == 200:
        print(f"[ok] Repository already hai: {login}/{repo}")
    elif status == 404:
        status, created = github(
            "POST", "/user/repos", token,
            {
                "name": repo,
                "private": private,
                "auto_init": False,
                "description": "MYRA AI ULTRA - Android voice assistant (Kotlin + Compose)",
            },
        )
        if status not in (200, 201):
            die(f"Repository create fail (HTTP {status}): {created.get('message', 'unknown error')}")
        print(f"[ok] Repository bana diya: {login}/{repo}")
    else:
        die(f"Repository check fail (HTTP {status}).")

    if not os.path.isdir(os.path.join(HERE, ".git")):
        git(["init", "-b", "main"])
    git(["add", "-A"])

    secrets = staged_secret_files()
    if secrets:
        die("Ye files secret lag rahi hain, push roka gaya:\n  " + "\n  ".join(secrets)
            + "\nInhe .gitignore me daal kar git rm --cached <file> chalayein.")

    has_identity = git(["config", "user.email"], check=False).returncode == 0
    commit_env = {}
    if not has_identity:
        email = f"{login}@users.noreply.github.com"
        commit_env = {
            "GIT_AUTHOR_NAME": login, "GIT_AUTHOR_EMAIL": email,
            "GIT_COMMITTER_NAME": login, "GIT_COMMITTER_EMAIL": email,
        }

    nothing_staged = git(["diff", "--cached", "--quiet"], check=False).returncode == 0
    has_commits = git(["rev-parse", "--verify", "HEAD"], check=False).returncode == 0
    if not nothing_staged or not has_commits:
        message = "MYRA AI ULTRA: project update" if has_commits else "MYRA AI ULTRA: initial commit"
        git(["commit", "-m", message], extra_env=commit_env)
        print("[ok] Commit ban gaya.")
    else:
        print("[ok] Naya change nahi hai, commit skip.")

    git(["remote", "remove", "origin"], check=False)
    git(["remote", "add", "origin", f"https://github.com/{login}/{repo}.git"])

    # The token is sent as an HTTP header via environment config, only for this push.
    basic = base64.b64encode(f"x-access-token:{token}".encode()).decode()
    auth_pairs = [("http.extraheader", f"AUTHORIZATION: basic {basic}")]
    del token, basic

    print("Push ho raha hai...")
    result = git(["push", "-u", "origin", "main"], pairs=auth_pairs, check=False)
    if result.returncode != 0:
        die("Push fail hua. GitHub par pehle se alag history ho sakti hai.\n" + result.stderr.strip())

    print(f"\n[done] Upload complete: https://github.com/{login}/{repo}")


if __name__ == "__main__":
    try:
        main()
    except KeyboardInterrupt:
        die("Cancel kiya gaya.")
