# Third-party notices

## OrbisKit application baseline

This PS4 Install Cleaner build is based on and modifies **OrbisKit** by hiya1985:
https://github.com/hiya1985/OrbisKit

Pinned upstream commit: `19e59033800cc6e1d77094ad49822baf0cca04f2` (OrbisKit 1.04 source baseline).

OrbisKit is distributed under the MIT License. The upstream license text is retained in the
`vendor/OrbisKit/LICENSE` submodule file and copied into the PS4 package as `LICENSE`.
The upstream source is retained as a pinned Git submodule; the Install Cleaner overlay and
new read-only inventory scanner are maintained separately in this repository.

The legacy OrbisKit feature that deletes redundant `.pkg` files is disabled in the cleaner
build. PKG files are protected and are not candidates for this application's cleanup policy.

## OrbisKit filesystem stat-layout reference

The earlier PS4-specific `struct stat` layout compatibility in
`install-cleaner/src/kstat.h` also references the documented approach in OrbisKit by hiya1985.

MIT License

Copyright (c) 2026 hiya1985

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

## GoldHEN Plugin SDK

The PS4 build links the GoldHEN Plugin SDK for the optional GoldHEN sandbox
escape API used to obtain read-only inventory access to filesystem locations
outside the application's normal sandbox:
https://github.com/GoldHEN/GoldHEN_Plugins_SDK

MIT License

Copyright (c) 2022 GoldHEN

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

## PS4-Games-Installer transaction-state research

The BGFT task identity/progress behavior is being studied from:
https://github.com/e1z0/PS4-Games-Installer

No source code from that GPL-2.0 project is included in this build at this stage. If code is
later copied or adapted, its GPL-2.0 requirements and complete corresponding source will be
handled before distribution.
