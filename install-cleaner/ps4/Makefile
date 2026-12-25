TITLE       := PS4 Install Cleaner
VERSION     := 0.1.0
TITLE_ID    := ICLE00001
CONTENT_ID  := IV0000-ICLE00001_00-INSTALLCLEANER01
TOOLCHAIN   := $(OO_PS4_TOOLCHAIN)
CC          := clang
CCX         := clang++
LD          := ld.lld
PLATFORM    := ../../native/ps4/platform
INTDIR      := build
PKGTOOLS    := $(TOOLCHAIN)/bin/linux
RUNTIME_MODULES := sce_module/libc.prx sce_module/libSceFios2.prx
GOLDHEN_SDK := tools/GoldHEN_Plugins_SDK
ABOUT_ASSET := sce_sys/about/right.sprx

CFLAGS      := --target=x86_64-pc-freebsd12-elf -fPIC -funwind-tables -c -DIC_USE_ORBIS_KSTAT -isysroot $(TOOLCHAIN) -isystem $(TOOLCHAIN)/include
CXXFLAGS    := $(CFLAGS) -DIC_USE_GOLDHEN -isystem $(TOOLCHAIN)/include/c++/v1 -I$(PLATFORM) -I../src -I$(GOLDHEN_SDK)/include
LIBS        := -lGoldHEN_Hook -lc -lkernel -lc++ -lSceVideoOut -lScePad -lSceUserService -lSceSysmodule
LDFLAGS     := -m elf_x86_64 -pie --script $(TOOLCHAIN)/link.x --eh-frame-hdr -L$(TOOLCHAIN)/lib -L$(GOLDHEN_SDK) $(LIBS) $(TOOLCHAIN)/lib/crt1.o
OBJS        := $(INTDIR)/main.o $(INTDIR)/graphics.o $(INTDIR)/scanner.o

.PHONY: all clean verify-pkg
all: $(CONTENT_ID).pkg verify-pkg

$(INTDIR):
	mkdir -p $@

$(INTDIR)/main.o: main.cpp ../src/scanner.h $(PLATFORM)/graphics.h $(GOLDHEN_SDK)/include/GoldHEN.h | $(INTDIR)
	$(CCX) $(CXXFLAGS) -o $@ $<

$(INTDIR)/graphics.o: $(PLATFORM)/graphics.cpp $(PLATFORM)/graphics.h | $(INTDIR)
	$(CCX) $(CXXFLAGS) -o $@ $<

$(INTDIR)/scanner.o: ../src/scanner.c ../src/scanner.h ../src/kstat.h | $(INTDIR)
	$(CC) $(CFLAGS) -I../src -o $@ $<

# The console must receive the FSELF eboot.bin, never the intermediate ELF/OELF.
eboot.bin: $(OBJS) $(GOLDHEN_SDK)/libGoldHEN_Hook.a
	$(LD) $(OBJS) -o $(INTDIR)/install-cleaner.elf $(LDFLAGS)
	test -s $(GOLDHEN_SDK)/libGoldHEN_Hook.a
	test -s $(INTDIR)/install-cleaner.elf
	./tools/create-fself -in=$(INTDIR)/install-cleaner.elf -out=$(INTDIR)/install-cleaner.oelf --eboot "eboot.bin" --paid 0x3800000000000011
	test -s $(INTDIR)/install-cleaner.oelf
	test -s eboot.bin
	! cmp -s $(INTDIR)/install-cleaner.elf eboot.bin
	! cmp -s $(INTDIR)/install-cleaner.oelf eboot.bin

sce_sys/icon0.png: ../../native/ps4/scripts/make_icon.py
	mkdir -p sce_sys
	python3 $< $@

sce_sys/param.sfo: Makefile
	mkdir -p sce_sys
	$(PKGTOOLS)/PkgTool.Core sfo_new $@
	$(PKGTOOLS)/PkgTool.Core sfo_setentry $@ APP_TYPE --type Integer --maxsize 4 --value 1
	$(PKGTOOLS)/PkgTool.Core sfo_setentry $@ APP_VER --type Utf8 --maxsize 8 --value '$(VERSION)'
	$(PKGTOOLS)/PkgTool.Core sfo_setentry $@ ATTRIBUTE --type Integer --maxsize 4 --value 0
	$(PKGTOOLS)/PkgTool.Core sfo_setentry $@ CATEGORY --type Utf8 --maxsize 4 --value 'gd'
	$(PKGTOOLS)/PkgTool.Core sfo_setentry $@ CONTENT_ID --type Utf8 --maxsize 48 --value '$(CONTENT_ID)'
	$(PKGTOOLS)/PkgTool.Core sfo_setentry $@ DOWNLOAD_DATA_SIZE --type Integer --maxsize 4 --value 0
	$(PKGTOOLS)/PkgTool.Core sfo_setentry $@ SYSTEM_VER --type Integer --maxsize 4 --value 0
	$(PKGTOOLS)/PkgTool.Core sfo_setentry $@ TITLE --type Utf8 --maxsize 128 --value '$(TITLE)'
	$(PKGTOOLS)/PkgTool.Core sfo_setentry $@ TITLE_ID --type Utf8 --maxsize 12 --value '$(TITLE_ID)'
	$(PKGTOOLS)/PkgTool.Core sfo_setentry $@ VERSION --type Utf8 --maxsize 8 --value '$(VERSION)'

# Explicit GP4 keeps the root tree complete. Include OpenOrbis runtime stubs
# that the PS4 loader expects in sce_module for this homebrew runtime.
pkg.gp4: eboot.bin sce_sys/param.sfo sce_sys/icon0.png $(ABOUT_ASSET) $(RUNTIME_MODULES)
	test -s eboot.bin
	test -s sce_sys/param.sfo
	test -s sce_sys/icon0.png
	test -s $(ABOUT_ASSET)
	test -s sce_module/libc.prx
	test -s sce_module/libSceFios2.prx
	@printf '<?xml version="1.0"?>\n' > $@
	@printf '<psproject fmt="gp4" version="1000">\n' >> $@
	@printf '\t<volume>\n' >> $@
	@printf '\t\t<volume_type>pkg_ps4_app</volume_type>\n' >> $@
	@printf '\t\t<volume_id>PS4VOLUME</volume_id>\n' >> $@
	@printf '\t\t<volume_ts>2026-12-25 00:00:00</volume_ts>\n' >> $@
	@printf '\t\t<package content_id="$(CONTENT_ID)" passcode="00000000000000000000000000000000" storage_type="digital50" app_type="full" />\n' >> $@
	@printf '\t\t<chunk_info chunk_count="1" scenario_count="1"><chunks><chunk id="0" layer_no="0" label="Chunk #0" /></chunks><scenarios default_id="0"><scenario id="0" type="sp" initial_chunk_count="1" label="Scenario #0">0</scenario></scenarios></chunk_info>\n' >> $@
	@printf '\t</volume>\n' >> $@
	@printf '\t<files img_no="0">\n' >> $@
	@printf '\t\t<file targ_path="eboot.bin" orig_path="eboot.bin" />\n' >> $@
	@printf '\t\t<file targ_path="sce_sys/param.sfo" orig_path="sce_sys/param.sfo" />\n' >> $@
	@printf '\t\t<file targ_path="sce_sys/icon0.png" orig_path="sce_sys/icon0.png" />\n' >> $@
	@printf '\t\t<file targ_path="sce_sys/about/right.sprx" orig_path="sce_sys/about/right.sprx" />\n' >> $@
	@printf '\t\t<file targ_path="sce_module/libc.prx" orig_path="sce_module/libc.prx" />\n' >> $@
	@printf '\t\t<file targ_path="sce_module/libSceFios2.prx" orig_path="sce_module/libSceFios2.prx" />\n' >> $@
	@printf '\t</files>\n' >> $@
	@printf '\t<rootdir><dir targ_name="sce_module"/><dir targ_name="sce_sys"><dir targ_name="about"/></dir></rootdir>\n' >> $@
	@printf '</psproject>\n' >> $@
	test -s $@
	grep -q 'content_id="$(CONTENT_ID)"' $@
	grep -q 'targ_path="eboot.bin"' $@
	grep -q 'targ_path="sce_sys/param.sfo"' $@
	grep -q 'targ_path="sce_sys/icon0.png"' $@
	grep -q 'targ_path="sce_sys/about/right.sprx"' $@
	grep -q 'targ_path="sce_module/libc.prx"' $@
	grep -q 'targ_path="sce_module/libSceFios2.prx"' $@
	grep -q '<rootdir>' $@

$(CONTENT_ID).pkg: pkg.gp4
	$(PKGTOOLS)/PkgTool.Core pkg_build $< .
	test -s $@

verify-pkg: $(CONTENT_ID).pkg
	test -s "$<"
	test "$(shell wc -c < $<)" -gt 1000000
	$(PKGTOOLS)/PkgTool.Core pkg_validate --verbose "$<"
	$(PKGTOOLS)/PkgTool.Core pkg_listentries "$<"

clean:
	rm -rf $(INTDIR) sce_sys/param.sfo eboot.bin pkg.gp4 $(CONTENT_ID).pkg
