# Python for `make ci`'s script checks, with the Play delivery client their tests import.
FROM python:3.12-slim
COPY requirements-play.txt /tmp/requirements-play.txt
RUN pip install --no-cache-dir --require-hashes --only-binary :all: -r /tmp/requirements-play.txt
