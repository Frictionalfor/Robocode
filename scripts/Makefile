CC ?= gcc
CFLAGS ?= -std=c11 -O2 -Wall -Wextra -Werror

ALL_BINS = run_gauntlet launch_battle breed_bot test_army_tools

.PHONY: all test clean

all: $(ALL_BINS)

run_gauntlet: run_gauntlet.c gauntlet_parser.h
	$(CC) $(CFLAGS) -o $@ run_gauntlet.c

launch_battle: launch_battle.c
	$(CC) $(CFLAGS) -o $@ launch_battle.c

breed_bot: breed_bot.c gauntlet_parser.h
	$(CC) $(CFLAGS) -o $@ breed_bot.c -lm

test_army_tools: test_army_tools.c gauntlet_parser.h
	$(CC) $(CFLAGS) -o $@ test_army_tools.c

test: test_army_tools
	./test_army_tools

clean:
	rm -f $(ALL_BINS)
