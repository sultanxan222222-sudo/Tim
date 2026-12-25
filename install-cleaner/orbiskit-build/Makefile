# Linux/OpenOrbis build for the pinned OrbisKit submodule + cleaner overlay.
UPSTREAM    := ../vendor/OrbisKit
TOOLCHAIN   := $(OO_PS4_TOOLCHAIN)
GOLDHEN_SDK := ../ps4/tools/GoldHEN_Plugins_SDK
TOOLS       := $(TOOLCHAIN)/bin/linux
BUILD       := build
TITLE       := PS4 Install Cleaner
VERSION     := 01.00
TITLE_ID    := ICLE00001
CONTENT_ID  := IV0000-ICLE00001_00-INSTALLCLEANER01
PKG         := $(CONTENT_ID).pkg

CC          := clang
LD          := ld.lld
CFLAGS      := --target=x86_64-pc-freebsd12-elf -fPIC -funwind-tables -O2 -Wall \
               -isysroot $(TOOLCHAIN) -isystem $(TOOLCHAIN)/include \
               -I$(UPSTREAM)/src -I$(UPSTREAM)/src/ext/helix-aac \
               -I$(GOLDHEN_SDK)/include -DUSE_GOLDHEN \
               -DAPP_VERSION='"1.00"'
LIBS        := -L$(TOOLCHAIN)/lib -L$(GOLDHEN_SDK) \
               -lGoldHEN_Hook -lc -lm -lkernel -lSceVideoOut \
               -lSceUserService -lScePad -lSceNet -lSceNetCtl \
               -lSceSystemService -lSceAudioOut -lSceAvPlayer \
               -lSceSysmodule -lSceBgft -lSceAppInstUtil
OBJS        := $(patsubst $(UPSTREAM)/src/%.c,$(BUILD)/%.o,$(wildcard $(UPSTREAM)/src/*.c)) \
               $(patsubst $(UPSTREAM)/src/ext/helix-aac/%.c,$(BUILD)/helix/%.o,$(wildcard $(UPSTREAM)/src/ext/helix-aac/*.c))

.PHONY: all clean
all: $(PKG)
	test -s "$(PKG)"
	$(TOOLS)/PkgTool.Core pkg_validate --verbose "$(PKG)"
	$(TOOLS)/PkgTool.Core pkg_listentries "$(PKG)"

$(BUILD):
	mkdir -p "$@"

$(BUILD)/helix:
	mkdir -p "$@"

$(BUILD)/%.o: $(UPSTREAM)/src/%.c | $(BUILD)
	$(CC) $(CFLAGS) -c "$<" -o "$@"

$(BUILD)/helix/%.o: $(UPSTREAM)/src/ext/helix-aac/%.c | $(BUILD)/helix
	$(CC) $(CFLAGS) -w -c "$<" -o "$@"

eboot.bin: $(OBJS)
	$(LD) -m elf_x86_64 -pie --script "$(TOOLCHAIN)/link.x" --eh-frame-hdr \
	  -o "$(BUILD)/eboot.elf" -L"$(TOOLCHAIN)/lib" -L"$(GOLDHEN_SDK)" \
	  "$(TOOLCHAIN)/lib/crt1.o" $(OBJS) $(LIBS)
	"../ps4/tools/create-fself" -in="$(BUILD)/eboot.elf" \
	  -out="$(BUILD)/eboot.oelf" --eboot "eboot.bin" --paid 0x3800000000000011
	test -s eboot.bin
	! cmp -s "$(BUILD)/eboot.elf" eboot.bin
	! cmp -s "$(BUILD)/eboot.oelf" eboot.bin

sce_sys/param.sfo:
	mkdir -p sce_sys
	$(TOOLS)/PkgTool.Core sfo_new "$@"
	$(TOOLS)/PkgTool.Core sfo_setentry "$@" APP_TYPE --type Integer --maxsize 4 --value 1
	$(TOOLS)/PkgTool.Core sfo_setentry "$@" APP_VER --type Utf8 --maxsize 8 --value "$(VERSION)"
	$(TOOLS)/PkgTool.Core sfo_setentry "$@" ATTRIBUTE --type Integer --maxsize 4 --value 0
	$(TOOLS)/PkgTool.Core sfo_setentry "$@" CATEGORY --type Utf8 --maxsize 4 --value gd
	$(TOOLS)/PkgTool.Core sfo_setentry "$@" CONTENT_ID --type Utf8 --maxsize 48 --value "$(CONTENT_ID)"
	$(TOOLS)/PkgTool.Core sfo_setentry "$@" DOWNLOAD_DATA_SIZE --type Integer --maxsize 4 --value 0
	$(TOOLS)/PkgTool.Core sfo_setentry "$@" SYSTEM_VER --type Integer --maxsize 4 --value 0
	$(TOOLS)/PkgTool.Core sfo_setentry "$@" TITLE --type Utf8 --maxsize 128 --value "$(TITLE)"
	$(TOOLS)/PkgTool.Core sfo_setentry "$@" TITLE_ID --type Utf8 --maxsize 12 --value "$(TITLE_ID)"
	$(TOOLS)/PkgTool.Core sfo_setentry "$@" VERSION --type Utf8 --maxsize 8 --value "$(VERSION)"

pkg.gp4: eboot.bin sce_sys/param.sfo sce_sys/icon0.png sce_sys/about/right.sprx sce_module/libc.prx sce_module/libSceFios2.prx LICENSE THIRD_PARTY_NOTICES.md
	@printf '<?xml version="1.0"?>\n' > "$@"
	@printf '<psproject fmt="gp4" version="1000">\n' >> "$@"
	@printf '\t<volume>\n\t\t<volume_type>pkg_ps4_app</volume_type>\n' >> "$@"
	@printf '\t\t<volume_id>PS4VOLUME</volume_id>\n' >> "$@"
	@printf '\t\t<volume_ts>2026-12-25 00:00:00</volume_ts>\n' >> "$@"
	@printf '\t\t<package content_id="$(CONTENT_ID)" passcode="00000000000000000000000000000000" storage_type="digital50" app_type="full" />\n' >> "$@"
	@printf '\t\t<chunk_info chunk_count="1" scenario_count="1"><chunks><chunk id="0" layer_no="0" label="Chunk #0" /></chunks><scenarios default_id="0"><scenario id="0" type="sp" initial_chunk_count="1" label="Scenario #0">0</scenario></scenarios></chunk_info>\n' >> "$@"
	@printf '\t</volume>\n\t<files img_no="0">\n' >> "$@"
	@for f in eboot.bin sce_sys/param.sfo sce_sys/icon0.png sce_sys/about/right.sprx sce_module/libc.prx sce_module/libSceFios2.prx LICENSE THIRD_PARTY_NOTICES.md; do printf '\t\t<file targ_path="%s" orig_path="%s" />\n' "$f" "$f" >> "$@"; done
	@printf '\t</files>\n\t<rootdir><dir targ_name="sce_module"/><dir targ_name="sce_sys"><dir targ_name="about"/></dir></rootdir>\n' >> "$@"
	@printf '</psproject>\n' >> "$@"
	python3 -c 'import xml.etree.ElementTree as E; E.parse("pkg.gp4")'

LICENSE: $(UPSTREAM)/LICENSE
	cp "$<" "$@"

THIRD_PARTY_NOTICES.md: ../THIRD_PARTY_NOTICES.md
	cp "$<" "$@"

$(PKG): pkg.gp4
	mkdir -p "$(BUILD)/pkg"
	$(TOOLS)/PkgTool.Core pkg_build "$<" "$(BUILD)/pkg"
	cp "$(BUILD)/pkg/$(PKG)" "$@"

clean:
	rm -rf "$(BUILD)" eboot.bin pkg.gp4 "$(PKG)" sce_sys/param.sfo
