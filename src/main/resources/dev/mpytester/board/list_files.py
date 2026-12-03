# Runs on the board (through "mpremote run") and prints its whole file tree.
# Each entry is one line: MPT|<D or F>|<size in bytes>|<absolute path>
# The MPT prefix lets the application tell these lines apart from any other output.
import os

_DIRECTORY_FLAG = 0x4000


def _walk(directory):
    for entry in sorted(os.ilistdir(directory)):
        name, kind = entry[0], entry[1]
        path = directory.rstrip('/') + '/' + name
        if kind & _DIRECTORY_FLAG:
            print('MPT|D|0|' + path)
            _walk(path)
        else:
            size = entry[3] if len(entry) > 3 else 0
            print('MPT|F|%d|%s' % (size, path))


_walk('/')
