# Security notes

## Threat model

`io.github.trysac:saas-pricing-unit-economics` is a library and command line that reads one costs file and writes a report. It makes no network calls, reads no environment variables and never executes the analysed input.

Defended:

- **Oversized input**: the costs file is limited to 1048576 characters and 5000 lines; larger input is rejected with code `input_too_large` before parsing. `Cli.readFile` checks the file size before reading.
- **Deep or malformed YAML**: nesting is limited to depth 8; tabs, duplicate keys, bad indentation and unterminated quotes are rejected with code `invalid_yaml`.
- **Invalid values**: numbers must match a non-negative decimal of at most 15 integer digits and 10 fraction digits; currency must be three upper-case letters; plan count is at most 100; unknown keys are rejected.
- **Oversized messages**: error messages are truncated to 200 characters.
- **Markdown injection in tables**: the pipe character is escaped in table cells. JSON strings escape quotes, backslashes and control characters.
- **Non-determinism**: output order is stable and no clock or environment value enters the report.

Not defended:

- **Path choice**: `Cli.readFile` opens any path it is given; it does not restrict directories, follow-up symlinks or special files.
- **Full YAML**: the parser accepts only a subset of YAML; it does not handle anchors, flow collections or multi-line scalars, so unusual documents are rejected rather than interpreted.
- **Input contents**: the library cannot verify that the cost figures are correct. Results are projections, and a wrong input gives a wrong result.
- **Output consumers**: Markdown output is not sanitized beyond table pipe escaping; the caller must treat it as untrusted text if it is rendered.
- **Dependencies and build**: the build, lock files and supply-chain controls are not part of the reviewed code and are not verified here.

To report a vulnerability, see [SECURITY.md](../SECURITY.md).
