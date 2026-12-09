"use strict";

const net = require("node:net");

function assertLocalEmulatorHost(variableName, value) {
  if (typeof value !== "string" || value.length === 0 || value.trim() !== value) {
    throw new Error("EMULATOR_ONLY: " + variableName + " must be a local host:port");
  }

  let hostname;
  let portText;
  if (value.startsWith("[")) {
    const close = value.indexOf("]");
    if (close < 0 || value[close + 1] !== ":") {
      throw new Error("EMULATOR_ONLY: invalid " + variableName + " host:port");
    }
    hostname = value.slice(1, close);
    portText = value.slice(close + 2);
    if (net.isIP(hostname) !== 6) {
      throw new Error("EMULATOR_ONLY: invalid IPv6 address in " + variableName);
    }
  } else {
    const separator = value.lastIndexOf(":");
    if (separator <= 0 || value.indexOf(":") !== separator) {
      throw new Error("EMULATOR_ONLY: invalid " + variableName + " host:port");
    }
    hostname = value.slice(0, separator);
    portText = value.slice(separator + 1);
  }

  if (!/^\\d+$/.test(portText)) {
    throw new Error("EMULATOR_ONLY: invalid port in " + variableName);
  }
  const port = Number(portText);
  if (!Number.isInteger(port) || port < 1 || port > 65535) {
    throw new Error("EMULATOR_ONLY: invalid port in " + variableName);
  }

  const normalized = hostname.toLowerCase();
  const isLoopback = normalized === "localhost" ||
    normalized === "127.0.0.1" ||
    normalized === "::1";
  if (!isLoopback) {
    throw new Error("EMULATOR_ONLY: " + variableName + " must point to localhost, 127.0.0.1 or ::1");
  }
  return true;
}

module.exports = { assertLocalEmulatorHost };
