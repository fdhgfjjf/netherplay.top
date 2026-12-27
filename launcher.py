import json, shutil, subprocess, sys, threading, urllib.parse, urllib.request, webbrowser
import tkinter as tk
from tkinter import messagebox, simpledialog
from pathlib import Path
import minecraft_launcher_lib as mll

MC, LOADER = "1.21.11", "0.18.4"
ROOT = Path.home() / ".netherplay"
CFG = ROOT / "config.json"
REDIRECT = "https://login.microsoftonline.com/common/oauth2/nativeclient"
ROOT.mkdir(exist_ok=True)
cfg = json.loads(CFG.read_text()) if CFG.exists() else {}

def login():
    cid = client_id.get().strip()
    if not cid:
        raise ValueError("Впиши Azure Client ID (см. README)")
    ms = mll.microsoft_account
    if cfg.get("refresh") and cfg.get("client_id") == cid:
        try:
            return ms.complete_refresh(cid, None, REDIRECT, cfg["refresh"])
        except Exception:
            pass
    url, state, verifier = ms.get_secure_login_data(cid, REDIRECT)
    webbrowser.open(url)
    answer = simpledialog.askstring("Вход", "Войди в Microsoft и вставь сюда весь адрес пустой страницы:")
    if not answer:
        raise ValueError("Вход отменён")
    code = ms.parse_auth_code_url(answer, state)
    return ms.complete_login(cid, None, REDIRECT, code, verifier)

def say(text):
    root.after(0, lambda: status.set(text))

def fabric_api(mods):
    query = urllib.parse.urlencode({"game_versions": json.dumps([MC]), "loaders": '["fabric"]'})
    req = urllib.request.Request("https://api.modrinth.com/v2/project/fabric-api/version?" + query,
                                 headers={"User-Agent": "netherplay.top/1.0"})
    with urllib.request.urlopen(req, timeout=30) as r:
        file = json.load(r)[0]["files"][0]
    if not (mods / file["filename"]).exists():
        for old in mods.glob("fabric-api*.jar"):
            old.unlink()
        urllib.request.urlretrieve(file["url"], mods / file["filename"])

def run(account):
    try:
        say("Скачиваю Minecraft (в первый раз долго)...")
        mll.install.install_minecraft_version(MC, ROOT)
        java = mll.runtime.get_executable_path("java-runtime-delta", ROOT)
        say("Ставлю Fabric и моды...")
        mll.fabric.install_fabric(MC, ROOT, loader_version=LOADER, java=java)
        mods = ROOT / "mods"
        mods.mkdir(exist_ok=True)
        base = Path(getattr(sys, "_MEIPASS", Path(__file__).parent))
        shutil.copy(base / "netherplay.jar", mods / "netherplay.jar")
        fabric_api(mods)
        options = {"username": account["name"], "uuid": account["id"],
                   "token": account["access_token"], "gameDirectory": str(ROOT)}
        cmd = mll.command.get_minecraft_command(f"fabric-loader-{LOADER}-{MC}", ROOT, options)
        say("Игра запущена")
        subprocess.run(cmd, cwd=ROOT)
        say("Готов")
    except Exception as e:
        say(f"Ошибка: {e}")
    finally:
        root.after(0, lambda: button.config(state="normal"))

def play():
    try:
        account = login()
        if "access_token" not in account:
            raise ValueError("Не удалось войти")
    except Exception as e:
        messagebox.showerror("netherplay.top", str(e))
        return
    cfg.update(client_id=client_id.get().strip(), refresh=account["refresh_token"])
    CFG.write_text(json.dumps(cfg))
    button.config(state="disabled")
    threading.Thread(target=run, args=(account,), daemon=True).start()

root = tk.Tk()
root.title("netherplay.top")
root.geometry("420x250")
root.configure(bg="#15151c")
style = {"bg": "#15151c", "fg": "white"}
tk.Label(root, text="netherplay.top", font=("Segoe UI", 22, "bold"), **style).pack(pady=12)
tk.Label(root, text="Azure Client ID", **style).pack()
client_id = tk.Entry(root, width=42)
client_id.insert(0, cfg.get("client_id", ""))
client_id.pack()
button = tk.Button(root, text="ИГРАТЬ", width=20, height=2, bg="#3ba55d", fg="white", command=play)
button.pack(pady=15)
status = tk.StringVar(value="Готов")
tk.Label(root, textvariable=status, wraplength=390, **style).pack()
root.mainloop()
