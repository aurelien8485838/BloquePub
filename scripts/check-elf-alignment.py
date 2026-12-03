#!/usr/bin/env python3
"""Check PT_LOAD alignments in llvm-readelf -lW output, fail closed."""
import sys
from pathlib import Path

def verify(text):
    loads = [line.split() for line in text.splitlines() if line.strip().startswith('LOAD ')]
    if not loads:
        raise ValueError('No ELF LOAD segments found')
    for fields in loads:
        alignment = int(fields[-1], 0)
        offset, virtual = int(fields[1], 16), int(fields[2], 16)
        if (alignment < 16384 or alignment & (alignment - 1)
                or offset % alignment != virtual % alignment):
            raise ValueError(f'Invalid LOAD alignment: {fields}')
    return len(loads)

if __name__ == '__main__':
    print(f'{verify(Path(sys.argv[1]).read_text())} aligned ELF LOAD segments')
