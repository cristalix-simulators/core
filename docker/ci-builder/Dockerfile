# Pre-baked CI builder: Gradle 9 + JDK 25 + JDK 8 toolchain.
# Build once and push to $CI_REGISTRY_IMAGE/ci-builder:latest:
#   docker build -f docker/ci-builder/Dockerfile -t "$CI_REGISTRY_IMAGE/ci-builder:latest" .
#   docker push "$CI_REGISTRY_IMAGE/ci-builder:latest"
# This removes the `apt-get install openjdk-8-jdk-headless` (~1-2 min) from every build/publish job.
FROM gradle:9-jdk25

USER root

RUN apt-get update \
    && apt-get install -y --no-install-recommends openjdk-8-jdk-headless \
    && rm -rf /var/lib/apt/lists/*

# Pre-declare the JDK 8 toolchain location for Gradle Foojay auto-detection fallback.
ENV JAVA8_HOME=/usr/lib/jvm/java-8-openjdk-amd64

USER gradle
