# What limits delivery?

Simulation results with no packet loss and the inventory handshake off, averaged over 3 layouts. The app uses a forwarding cap of 6, a hop limit of 7 and rate limits on. Rows with other values run a modified copy and do not describe the app. Delivery receipts keep a hop limit of 7 in every row.

| Question | Phones | Neighbours | Forward cap | Hop limit | Messages | Rate limits | Broadcast: within hop limit | Broadcast: all phones | Private delivered | Transfers per phone |
|---|---|---|---|---|---|---|---|---|---|---|
| Forwarding cap | 200 | 8 | 6 | 7 | 25 | on | 75.4% | 37.9% | 80.0% | 71.4 |
| Forwarding cap | 200 | 8 | 12 | 7 | 25 | on | 79.8% | 40.1% | 85.0% | 141.2 |
| Forwarding cap | 200 | 8 | 24 | 7 | 25 | on | 81.7% | 41.0% | 83.3% | 243.3 |
| Forwarding cap | 200 | 16 | 6 | 7 | 25 | on | 53.5% | 51.3% | 53.3% | 80.8 |
| Forwarding cap | 200 | 16 | 12 | 7 | 25 | on | 66.4% | 63.8% | 68.3% | 209.3 |
| Forwarding cap | 200 | 16 | 24 | 7 | 25 | on | 69.6% | 66.8% | 70.0% | 392.3 |
| Hop limit | 200 | 8 | 6 | 15 | 25 | on | 95.7% | 90.8% | 91.7% | 151.3 |
| Hop limit | 200 | 8 | 24 | 15 | 25 | on | 92.7% | 88.0% | 90.0% | 476.2 |
| Heavy traffic | 100 | 8 | 6 | 7 | 300 | on | 31.7% | 23.7% | 38.0% | 516.0 |
| Heavy traffic | 100 | 8 | 6 | 7 | 300 | off | 64.5% | 48.5% | 67.3% | 943.8 |
| Heavy traffic | 100 | 8 | 24 | 7 | 300 | off | 67.1% | 50.5% | 70.0% | 3071.8 |
