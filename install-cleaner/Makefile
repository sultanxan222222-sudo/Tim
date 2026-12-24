CC ?= cc
CFLAGS ?= -std=c11 -Wall -Wextra -Werror -pedantic -O2

.PHONY: test clean

test: build/test_safe_policy build/test_scanner
	./build/test_safe_policy
	./build/test_scanner

build:
	mkdir -p build

build/test_safe_policy: src/safe_policy.c tests/test_safe_policy.c src/safe_policy.h | build
	$(CC) $(CFLAGS) src/safe_policy.c tests/test_safe_policy.c -o $@

build/test_scanner: src/scanner.c tests/test_scanner.c src/scanner.h | build
	$(CC) $(CFLAGS) src/scanner.c tests/test_scanner.c -o $@

clean:
	rm -rf build
