CC ?= cc
CFLAGS ?= -std=c11 -Wall -Wextra -Werror -pedantic -O2

.PHONY: test clean

test: build/test_safe_policy
	./build/test_safe_policy

build:
	mkdir -p build

build/test_safe_policy: src/safe_policy.c tests/test_safe_policy.c src/safe_policy.h | build
	$(CC) $(CFLAGS) src/safe_policy.c tests/test_safe_policy.c -o $@

clean:
	rm -rf build
