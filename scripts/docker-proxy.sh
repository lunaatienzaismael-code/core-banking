#!/bin/sh
# Sourced by the RUN steps of the service Dockerfiles that download from the
# network (`. scripts/docker-proxy.sh`). A no-op unless the build is given
#   --build-arg HTTPS_PROXY=<url>  and  --secret id=proxy_ca,src=<CA bundle>
# which is how a build behind a TLS-intercepting proxy (issue #76, e.g. a cloud
# agent session) reaches Maven Central. Builds without them are unchanged.
#
# - the CA bundle goes into the build stage's system trust store, which the
#   wrapper's wget reads (a bundle holds many certificates; `keytool
#   -importcert` would import only the first);
# - Maven ignores the JVM proxy properties and only honours the proxies of
#   settings.xml, so one is written for the build stage's user.
# Only the build stage is touched: the runtime image never sees either.

CA=/run/secrets/proxy_ca
if [ -s "$CA" ]; then
  cp "$CA" /usr/local/share/ca-certificates/proxy-ca.crt
  update-ca-certificates > /dev/null 2>&1
  if [ -n "${HTTPS_PROXY:-}" ]; then
    hostport="${HTTPS_PROXY#*://}"
    hostport="${hostport%%/*}"
    mkdir -p "$HOME/.m2"
    cat > "$HOME/.m2/settings.xml" <<SETTINGS
<settings>
  <proxies>
    <proxy><id>build-https</id><active>true</active><protocol>https</protocol><host>${hostport%:*}</host><port>${hostport##*:}</port></proxy>
    <proxy><id>build-http</id><active>true</active><protocol>http</protocol><host>${hostport%:*}</host><port>${hostport##*:}</port></proxy>
  </proxies>
</settings>
SETTINGS
  fi
fi
