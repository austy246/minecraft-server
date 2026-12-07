"""Minimal RCON client: python rcon.py <host> <port> <password> <command...>"""
import socket
import struct
import sys


def packet(rid, kind, body):
    data = struct.pack("<ii", rid, kind) + body.encode("utf-8") + b"\x00\x00"
    return struct.pack("<i", len(data)) + data


def read(sock):
    size = struct.unpack("<i", sock.recv(4))[0]
    buf = b""
    while len(buf) < size:
        buf += sock.recv(size - len(buf))
    rid, kind = struct.unpack("<ii", buf[:8])
    return rid, buf[8:-2].decode("utf-8", "replace")


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    host, port, pw = sys.argv[1], int(sys.argv[2]), sys.argv[3]
    cmd = " ".join(sys.argv[4:])
    s = socket.create_connection((host, port), timeout=600)
    s.sendall(packet(1, 3, pw))
    rid, _ = read(s)
    if rid == -1:
        sys.exit("RCON: spatne heslo")
    s.sendall(packet(2, 2, cmd))
    _, out = read(s)
    print(out)


if __name__ == "__main__":
    main()
