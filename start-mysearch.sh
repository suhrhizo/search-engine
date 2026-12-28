#!/bin/bash

export JAVA_HOME=/usr/lib/jvm/java-8-openjdk-amd64

cd "$HOME/search-engine" || exit 1

java -cp "$HOME/search-engine:$HOME/nutch-0.9:$HOME/nutch-0.9/conf:$HOME/nutch-0.9/nutch-0.9.jar:$HOME/nutch-0.9/nutch-0.9.job:$HOME/nutch-0.9/lib/*:$HOME/nutch-0.9/lib/jetty-ext/*" SearchServer
