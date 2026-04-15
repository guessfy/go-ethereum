# Java block sync bootstrap

This directory provides a minimal Java bootstrap to begin syncing Ethereum block data
through JSON-RPC without adding third-party dependencies.

## What it does

- Connects to an Ethereum JSON-RPC endpoint (default: `http://127.0.0.1:8545`).
- Reads the latest block number via `eth_blockNumber`.
- Sequentially fetches block headers with `eth_getBlockByNumber`.
- Prints sync progress continuously.

## Build

```bash
cd java-sync
javac src/EthRpcSync.java
```

## Run

```bash
# default endpoint: http://127.0.0.1:8545
java -cp src EthRpcSync

# custom endpoint
java -cp src EthRpcSync http://127.0.0.1:8545
```

## Notes

- This is an initial sync scaffold, not a full execution client.
- For production use, add proper JSON parsing, persistence, reorg handling, and parallel sync.
