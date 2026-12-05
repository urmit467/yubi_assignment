# One-command execution routine for the High-Precision Bond Pricing Engine.
# `make run` builds the pinned image and runs end-to-end pricing on sample
# evaluation data. Requires Docker.

IMAGE := bond-pricing-engine
CONTAINER_ARGS ?=

.PHONY: run build test shell clean

# Build the production image + price the sample bond set (end-to-end).
run: build
	docker run --rm $(IMAGE) --sample

# Build the pinned production image only.
build:
	docker build -t $(IMAGE) .

# Run the invariant / edge-case test suite inside the builder container
# (the slim runtime image ships only the jar, not maven).
test:
	docker build --target builder -t $(IMAGE)-test .
	docker run --rm --entrypoint mvn $(IMAGE)-test test 2>&1 | tail -n 25

# Drop into a container shell for inspection.
shell:
	docker run --rm -it $(IMAGE) sh

clean:
	docker rmi -f $(IMAGE) 2>/dev/null || true
