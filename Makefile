# ARA 325 — agente de equações diferenciais parciais em Java 17
# Compila com o javac do JDK, sem dependências externas.

JAVAC := javac
JAVA := java
JAR := ara325.jar
SRC := $(wildcard src/ara325/*.java)
TEST_SRC := test/ara325/Ara325Test.java
OUT := out
OUT_TEST := out-test

.PHONY: build test check run demo serve clean

build: $(JAR)

$(JAR): $(SRC)
	@mkdir -p $(OUT)
	$(JAVAC) -encoding UTF-8 -d $(OUT) $(SRC)
	jar --create --file $(JAR) --main-class ara325.Main -C $(OUT) .

test: $(JAR)
	@mkdir -p $(OUT_TEST)
	$(JAVAC) -encoding UTF-8 -cp $(OUT) -d $(OUT_TEST) $(TEST_SRC)
	$(JAVA) -cp $(OUT):$(OUT_TEST) ara325.Ara325Test

check: test build

run: $(JAR)
	$(JAVA) -jar $(JAR)

demo: $(JAR)
	$(JAVA) -jar $(JAR) demo

serve: $(JAR)
	$(JAVA) -jar $(JAR) serve

clean:
	rm -rf $(OUT) $(OUT_TEST) $(JAR)
