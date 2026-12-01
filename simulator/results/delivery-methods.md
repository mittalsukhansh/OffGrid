# Delivery methods compared

Simulation results: 200 phones, 3 layouts, 40 private messages and 5 broadcasts per layout, followed for 10 minutes. Private recipients are within 7 hops when the message is sent. Only "App as built" describes the app; the other methods exist only in the simulator. Radio collisions are not modelled, which favours methods that send more.

## Normal (8 neighbours, 5% loss)

| Method | Private delivered | Receipt back | Broadcast: all phones | Median delay (s) | Transfers per phone |
|---|---|---|---|---|---|
| App as built | 70.8% | 66.7% | 35.3% | 4.6 | 118.1 |
| App + resend | 84.2% | 78.3% | 35.3% | 4.6 | 189.8 |
| Flooding | 80.0% | 75.8% | 41.3% | 4.4 | 304.4 |
| Flooding + resend | 95.8% | 92.5% | 41.2% | 4.5 | 457.3 |
| Flooding + resend, hop limit 15 | 100.0% | 100.0% | 79.5% | 9.8 | 1362.9 |

## Bad radio (50% loss)

| Method | Private delivered | Receipt back | Broadcast: all phones | Median delay (s) | Transfers per phone |
|---|---|---|---|---|---|
| App as built | 62.5% | 55.0% | 28.6% | 19.8 | 85.2 |
| App + resend | 72.5% | 59.2% | 29.5% | 21.0 | 160.9 |
| Flooding | 63.3% | 50.8% | 28.9% | 24.7 | 165.3 |
| Flooding + resend | 77.5% | 64.2% | 28.7% | 25.9 | 304.1 |
| Flooding + resend, hop limit 15 | 95.0% | 90.8% | 66.9% | 98.1 | 491.4 |

## Crowded (16 neighbours)

| Method | Private delivered | Receipt back | Broadcast: all phones | Median delay (s) | Transfers per phone |
|---|---|---|---|---|---|
| App as built | 48.3% | 40.8% | 45.8% | 4.9 | 139.4 |
| App + resend | 54.2% | 50.0% | 45.8% | 4.9 | 302.8 |
| Flooding | 73.3% | 68.3% | 69.1% | 8.4 | 1573.3 |
| Flooding + resend | 89.2% | 84.2% | 68.8% | 8.4 | 2812.1 |
| Flooding + resend, hop limit 15 | 100.0% | 100.0% | 98.1% | 57.2 | 5315.0 |

## 30% of phones switching off and on

| Method | Private delivered | Receipt back | Broadcast: all phones | Median delay (s) | Transfers per phone |
|---|---|---|---|---|---|
| App as built | 91.7% | 84.2% | 29.7% | 5.5 | 115.0 |
| App + resend | 100.0% | 95.0% | 29.7% | 5.5 | 144.0 |
| Flooding | 97.5% | 92.5% | 35.7% | 5.4 | 571.5 |
| Flooding + resend | 98.3% | 95.8% | 35.5% | 5.4 | 646.6 |
| Flooding + resend, hop limit 15 | 100.0% | 100.0% | 79.1% | 19.9 | 1649.6 |

Rule checks: 33546431, rules broken: 0.
