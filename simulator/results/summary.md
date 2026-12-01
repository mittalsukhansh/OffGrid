# Load test results

Simulation results, not measurements of real phones or radios. Each row is the average of 3 random layout(s). Unless the row says otherwise: about 8 neighbours per phone, 5% packet loss, hop limit 7, 5 broadcasts and 20 private messages. A percentage within the hop limit only counts phones that had a short enough path when the message was sent, so rows with different hop limits, or with phones switching off, are measured against different sets of phones. Delivery receipts always use the app's fixed hop limit of 7, including in rows where messages use another value.

## Network size

| Scenario | Phones | Broadcast: within hop limit | Broadcast: all phones | Private delivered | Receipt back | Median delay (s) | Transfers per phone | Rate-limit drops | Violations |
|---|---|---|---|---|---|---|---|---|---|
| 10 phones | 10 | 100.0% | 100.0% | 98.3% | 98.3% | 1.6 | 210.2 | 293 | 0 |
| 50 phones | 50 | 91.0% | 89.8% | 91.7% | 88.3% | 4.1 | 188.4 | 1397 | 0 |
| 100 phones | 100 | 80.6% | 62.0% | 75.0% | 73.3% | 4.7 | 116.9 | 737 | 0 |
| 250 phones | 250 | 74.0% | 33.3% | 78.3% | 68.3% | 4.6 | 57.5 | 196 | 0 |
| 500 phones | 500 | 79.4% | 18.7% | 73.3% | 66.7% | 4.8 | 31.7 | 6 | 0 |
| 1000 phones | 1000 | 72.5% | 10.3% | 73.3% | 63.3% | 5.0 | 17.4 | 19 | 0 |
| 2000 phones | 2000 | 67.7% | 5.3% | 71.7% | 63.3% | 4.6 | 9.2 | 0 | 0 |

## Packet loss

| Scenario | Phones | Broadcast: within hop limit | Broadcast: all phones | Private delivered | Receipt back | Median delay (s) | Transfers per phone | Rate-limit drops | Violations |
|---|---|---|---|---|---|---|---|---|---|
| 0% loss | 200 | 73.8% | 37.1% | 75.0% | 70.0% | 4.6 | 69.2 | 381 | 0 |
| 10% loss | 200 | 72.7% | 36.3% | 80.0% | 65.0% | 4.8 | 69.9 | 178 | 0 |
| 30% loss | 200 | 69.7% | 34.9% | 73.3% | 63.3% | 6.2 | 60.2 | 0 | 0 |
| 50% loss | 200 | 61.8% | 30.9% | 66.7% | 48.3% | 16.1 | 49.8 | 0 | 0 |
| 70% loss | 200 | 51.4% | 25.9% | 58.3% | 41.7% | 50.0 | 40.7 | 0 | 0 |

## Hop limit

| Scenario | Phones | Broadcast: within hop limit | Broadcast: all phones | Private delivered | Receipt back | Median delay (s) | Transfers per phone | Rate-limit drops | Violations |
|---|---|---|---|---|---|---|---|---|---|
| Hop limit 1 | 500 | 83.2% | 1.0% | 85.0% | 83.3% | 1.0 | 13.3 | 0 | 0 |
| Hop limit 3 | 500 | 76.4% | 4.4% | 61.7% | 60.0% | 2.2 | 12.9 | 3 | 0 |
| Hop limit 7 | 500 | 79.4% | 18.7% | 73.3% | 66.7% | 4.8 | 31.7 | 6 | 0 |
| Hop limit 11 | 500 | 74.7% | 36.9% | 81.7% | 31.7% | 6.9 | 56.7 | 210 | 0 |
| Hop limit 15 | 500 | 77.7% | 59.6% | 73.3% | 23.3% | 9.3 | 85.0 | 853 | 0 |

## Phones going off and on

| Scenario | Phones | Broadcast: within hop limit | Broadcast: all phones | Private delivered | Receipt back | Median delay (s) | Transfers per phone | Rate-limit drops | Violations |
|---|---|---|---|---|---|---|---|---|---|
| 10% switched off | 200 | 85.2% | 31.9% | 78.3% | 76.7% | 5.1 | 65.6 | 98 | 0 |
| 30% switched off | 200 | 91.1% | 36.9% | 95.0% | 90.0% | 6.3 | 65.4 | 67 | 0 |
| 50% switched off | 200 | 90.1% | 30.8% | 95.0% | 90.0% | 16.6 | 61.2 | 90 | 0 |

## Stress

| Scenario | Phones | Broadcast: within hop limit | Broadcast: all phones | Private delivered | Receipt back | Median delay (s) | Transfers per phone | Rate-limit drops | Violations |
|---|---|---|---|---|---|---|---|---|---|
| 300 messages in a minute | 100 | 33.4% | 25.1% | 34.8% | 29.7% | 5.4 | 506.6 | 23008 | 0 |

## What limits delivery (no packet loss)

| Scenario | Phones | Broadcast: within hop limit | Broadcast: all phones | Private delivered | Receipt back | Median delay (s) | Transfers per phone | Rate-limit drops | Violations |
|---|---|---|---|---|---|---|---|---|---|
| About 4 neighbours | 200 | 94.5% | 7.6% | 96.7% | 93.3% | 2.8 | 21.2 | 0 | 0 |
| About 6 neighbours | 200 | 87.1% | 27.7% | 88.3% | 78.3% | 4.2 | 50.8 | 81 | 0 |
| About 8 neighbours | 200 | 73.8% | 37.1% | 75.0% | 70.0% | 4.6 | 69.2 | 381 | 0 |
| About 16 neighbours | 200 | 53.9% | 51.8% | 55.0% | 43.3% | 5.1 | 80.9 | 2853 | 0 |
| 8 neighbours, rate limits off | 200 | 75.2% | 37.8% | 73.3% | 70.0% | 4.8 | 68.8 | 0 | 0 |
| 8 neighbours, inventory off | 200 | 75.4% | 37.9% | 80.0% | 73.3% | 4.6 | 71.4 | 1 | 0 |

## Crowded area

| Scenario | Phones | Broadcast: within hop limit | Broadcast: all phones | Private delivered | Receipt back | Median delay (s) | Transfers per phone | Rate-limit drops | Violations |
|---|---|---|---|---|---|---|---|---|---|
| About 100 neighbours | 300 | 36.0% | 36.0% | 30.0% | 21.7% | 5.1 | 49.7 | 817510 | 0 |
| About 100 neighbours, rate limits off | 300 | 37.0% | 37.0% | 35.0% | 26.7% | 4.9 | 53.0 | 0 | 0 |
| About 100 neighbours, inventory off | 300 | 37.3% | 37.3% | 36.7% | 31.7% | 4.8 | 54.4 | 24 | 0 |

## Rules checked

11750735 individual checks across all runs.

| Rule broken | Times |
|---|---|
| More than 3 sends at once from one phone | 0 |
| More than 20 packets in one connection | 0 |
| One phone forwarded a packet more than 6 times | 0 |
| One phone sent a packet to one neighbour more than 3 times | 0 |
| Relay queue grew beyond 200 packets | 0 |
| Packet sent with no hops left | 0 |
| Packet sent after its 10 minute lifetime | 0 |
| Relay scheduler reported an error | 0 |
