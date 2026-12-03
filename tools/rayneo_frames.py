"""Decode RayNeo iO frames from an Android btsnoop_hci.log.

Usage: python3 tools/rayneo_frames.py btsnoop_hci.log [LE connection handle, default: auto]
Prints one line per frame: direction, seq, channel, command id, command name / JSON keys.
Values are not printed (logs contain personal data); add --values to show them.
"""
import json, os, struct, sys
sys.path.insert(0, os.path.dirname(__file__))
import btsnoop

def varint(b, i):
    v = s = 0
    while True:
        c = b[i]; i += 1; v |= (c & 0x7f) << s; s += 7
        if not c & 0x80: return v, i

def pb(b):
    i = 0; f = {}
    while i < len(b):
        key, i = varint(b, i); fn, wt = key >> 3, key & 7
        if wt == 0: v, i = varint(b, i)
        elif wt == 2: l, i = varint(b, i); v = b[i:i+l]; i += l
        else: break
        f[fn] = v
    return f

def crc16_xmodem(data):
    c = 0
    for b in data:
        c ^= b << 8
        for _ in range(8): c = ((c << 1) ^ 0x1021) & 0xffff if c & 0x8000 else (c << 1) & 0xffff
    return c

def frames(buf):
    i = 0
    while i + 6 <= len(buf):
        if buf[i:i+2] != b'\xaa\x55': i += 1; continue
        ln = struct.unpack('>H', buf[i+2:i+4])[0]
        yield bytes(buf[i:i+6+ln]); i += 6 + ln

def main():
    path = sys.argv[1]; show = '--values' in sys.argv
    streams = {'tx': bytearray(), 'rx': bytearray()}
    for ts, d, h, cid, pl in btsnoop.acl_att(path):
        if cid != 4 or not pl: continue
        if pl[0] == 0x52 and d == 'tx' and pl[3:5] == b'\xaa\x55' or (pl[0] == 0x52 and d == 'tx' and streams['tx']):
            streams['tx'] += pl[3:]
        elif pl[0] == 0x1b and d == 'rx' and (pl[3:5] == b'\xaa\x55' or streams['rx']):
            streams['rx'] += pl[3:]
    for d, buf in streams.items():
        for fr in frames(buf):
            seq, ch = struct.unpack('>H', fr[4:6])[0], fr[7]
            ok = crc16_xmodem(fr[4:-2]).to_bytes(2, 'big') == fr[-2:]
            body = fr[8:-2]; cmd = None
            try:
                if ch == 0x10: j = None
                elif body[:1] == b'{': j = json.loads(body)
                else: f = pb(body); cmd = f.get(2); j = json.loads(f[3])
            except Exception: j = None
            name = j.get('cmd') if isinstance(j, dict) else None
            desc = json.dumps(j)[:300] if show else (name or (list(j) if isinstance(j, dict) else ''))
            print(f"{d} seq={seq:<5} ch={ch:#04x} id={cmd} crc={'ok' if ok else 'BAD'} {desc}")

if __name__ == '__main__':
    main()
