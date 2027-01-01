#!/usr/bin/env bash
# Copyright (c) Sualeh Fatehi
# SPDX-License-Identifier: EPL-2.0

SCRIPT_PATH=$(readlink -f "$0")
SC_DIR=$(dirname "$SCRIPT_PATH")/..

java -XX:-UseBASE64Intrinsics -Xss16m -XX:MaxRAMPercentage=50 $SCHCRWLR_JAVA_OPTS -cp "$SC_DIR"/lib/*:"$SC_DIR"/config schemacrawler.scribe.commandline.schemaspy.SchemaSpyMain "$@"
