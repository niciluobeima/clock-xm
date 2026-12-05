# -*- coding: utf-8 -*-
"""
软件授权密钥生成工具 —— 开发侧专用，不随产品交付

算法必须与后端 com.ruoyi.clock.license.LicenseCrypto 完全一致：
    AES-128-CBC + PKCS7 填充 + Base64（无换行）

密钥与 IV 由两端硬编码，改动任一端都需同步另一端。
"""
import base64
import datetime
import os
import sys
import tkinter as tk
from tkinter import messagebox

from Crypto.Cipher import AES
from Crypto.Util.Padding import pad, unpad

KEY = b"ClockLic2026AESK"      # 16 bytes -> AES-128
IV = b"ClockLic2026IV!!"       # 16 bytes
DATE_FMT = "%Y-%m-%d %H:%M:%S"


def encrypt_date(plain: str) -> str:
    cipher = AES.new(KEY, AES.MODE_CBC, IV)
    ct = cipher.encrypt(pad(plain.encode("utf-8"), AES.block_size))
    return base64.b64encode(ct).decode("ascii")


def decrypt_key(b64: str) -> str:
    cipher = AES.new(KEY, AES.MODE_CBC, IV)
    pt = unpad(cipher.decrypt(base64.b64decode(b64)), AES.block_size)
    return pt.decode("utf-8")


def default_deadline(years: int = 1) -> str:
    today = datetime.date.today()
    try:
        d = today.replace(year=today.year + years)
    except ValueError:
        d = today.replace(year=today.year + years, day=28)
    return d.strftime("%Y-%m-%d 23:59:59")


class App:
    def __init__(self, root: tk.Tk):
        self.root = root
        root.title("软件授权密钥生成工具  |  开发侧使用")
        root.geometry("560x400")
        root.resizable(False, False)

        pad_y = 10
        frm = tk.Frame(root, padx=18, pady=14)
        frm.pack(fill="both", expand=True)

        tk.Label(frm, text="软件授权密钥生成", font=("Microsoft YaHei", 13, "bold")).pack(anchor="w")
        tk.Label(frm, text="生成 AES 加密的到期日期密钥串，用于 license.key 或到期页续期",
                 font=("Microsoft YaHei", 9), fg="#666").pack(anchor="w", pady=(2, 12))

        row1 = tk.Frame(frm)
        row1.pack(fill="x", pady=pad_y)
        tk.Label(row1, text="到期时间：", font=("Microsoft YaHei", 10)).pack(side="left")
        self.var_date = tk.StringVar(value=default_deadline(1))
        tk.Entry(row1, textvariable=self.var_date, font=("Consolas", 11), width=22).pack(side="left", padx=(0, 8))
        tk.Button(row1, text="+1年", command=lambda: self.var_date.set(default_deadline(1))).pack(side="left", padx=2)
        tk.Button(row1, text="+3年", command=lambda: self.var_date.set(default_deadline(3))).pack(side="left", padx=2)
        tk.Button(row1, text="2099", command=lambda: self.var_date.set("2099-12-31 23:59:59")).pack(side="left", padx=2)

        row2 = tk.Frame(frm)
        row2.pack(fill="x", pady=pad_y)
        tk.Label(row2, text="密钥串：", font=("Microsoft YaHei", 10)).pack(anchor="w")
        self.txt_key = tk.Text(row2, height=4, font=("Consolas", 10), wrap="char", bg="#f7f8fa")
        self.txt_key.pack(fill="x", pady=(4, 0))

        row3 = tk.Frame(frm)
        row3.pack(fill="x", pady=pad_y)
        tk.Button(row3, text="生成密钥", width=12, command=self.on_generate,
                  font=("Microsoft YaHei", 10)).pack(side="left")
        tk.Button(row3, text="复制密钥串", width=12, command=self.on_copy,
                  font=("Microsoft YaHei", 10)).pack(side="left", padx=8)
        tk.Button(row3, text="保存 license.key", width=16, command=self.on_save,
                  font=("Microsoft YaHei", 10)).pack(side="left")
        tk.Button(row3, text="验证密钥", width=10, command=self.on_verify,
                  font=("Microsoft YaHei", 10)).pack(side="left", padx=8)

        self.var_status = tk.StringVar(value="就绪")
        tk.Label(frm, textvariable=self.var_status, font=("Microsoft YaHei", 9),
                 fg="#2b6cb0", anchor="w").pack(fill="x", pady=(10, 0))

        tk.Label(frm, text="提示：本工具等价于授权私钥，切勿随产品交付客户。",
                 font=("Microsoft YaHei", 9), fg="#c53030", anchor="w").pack(fill="x", pady=(4, 0))

    def on_generate(self):
        text = self.var_date.get().strip()
        try:
            datetime.datetime.strptime(text, DATE_FMT)
        except ValueError:
            messagebox.showerror("格式错误", "日期格式应为：2027-12-04 23:59:59")
            return
        key = encrypt_date(text)
        self.txt_key.delete("1.0", "end")
        self.txt_key.insert("1.0", key)
        self.var_status.set(f"已生成，到期 {text}，密钥长度 {len(key)}")

    def on_copy(self):
        key = self.txt_key.get("1.0", "end").strip()
        if not key:
            messagebox.showinfo("提示", "请先生成密钥")
            return
        self.root.clipboard_clear()
        self.root.clipboard_append(key)
        self.var_status.set("密钥串已复制到剪贴板")

    def on_save(self):
        key = self.txt_key.get("1.0", "end").strip()
        if not key:
            messagebox.showinfo("提示", "请先生成密钥")
            return
        path = tk.filedialog.asksaveasfilename(
            title="保存 license.key", defaultextension=".key",
            initialfile="license.key", filetypes=[("License key", "*.key"), ("All files", "*.*")])
        if not path:
            return
        with open(path, "w", encoding="ascii", newline="\n") as f:
            f.write(key + "\n")
        self.var_status.set(f"已写入：{path}")

    def on_verify(self):
        key = self.txt_key.get("1.0", "end").strip()
        if not key:
            messagebox.showinfo("提示", "请先粘贴或生成密钥")
            return
        try:
            plain = decrypt_key(key)
            datetime.datetime.strptime(plain, DATE_FMT)
            self.var_status.set(f"验证通过：解密得到 {plain}")
        except Exception as e:
            messagebox.showerror("验证失败", f"密钥无效：{e}")


def main():
    root = tk.Tk()
    App(root)
    root.mainloop()


if __name__ == "__main__":
    main()
