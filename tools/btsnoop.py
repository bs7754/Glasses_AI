import struct, sys, collections
def records(path):
    d = open(path,'rb').read()
    assert d[:8] == b'btsnoop\0', d[:8]
    ver, dl = struct.unpack('>II', d[8:16]); off = 16
    while off + 24 <= len(d):
        olen, ilen, flags, drops, ts = struct.unpack('>IIIIq', d[off:off+24]); off += 24
        yield flags, ts, d[off:off+ilen]; off += ilen
def acl_att(path):
    """yield (ts, direction, handle, cid, l2cap payload) with simple reassembly"""
    buf = {}
    for flags, ts, p in records(path):
        if not p or p[0] != 2: continue
        hdr, ln = struct.unpack('<HH', p[1:5]); h = hdr & 0xfff; pb = (hdr >> 12) & 3
        data = p[5:5+ln]; dirn = 'rx' if flags & 1 else 'tx'
        key = (h, dirn)
        if pb in (0, 2):
            buf[key] = bytearray(data)
        else:
            if key not in buf: continue
            buf[key] += data
        b = buf[key]
        if len(b) >= 4:
            l2len, cid = struct.unpack('<HH', b[:4])
            if len(b) >= 4 + l2len:
                yield ts, dirn, h, cid, bytes(b[4:4+l2len]); del buf[key]
