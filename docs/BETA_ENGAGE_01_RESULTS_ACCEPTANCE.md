# BETA-ENGAGE-01F.6 — Results and rematch acceptance

## Source evidence
- 48d93a42347ad9f165f4f7589d65ab2a8b7d8f58: rules #590 (47301485991) and Android #1186 (47301485942) passed.
- c7cacd2a1724ca1588c17abcf383c279b28bbec7: responsive result layout; rules #591 (47302640101) and Android #1188 (47302639916) running at inspection; native visual skipped.
- No physical sign-off. Existing signed owner build 3004 remains unchanged.

## Acceptance matrix
Record exact APK identity, device, font scale, course, mode, observations and evidence. All physical rows OPEN.
| ID | Scenario | Required behavior |
|---|---|---|
| RESULT-01 | Solo win and loss | Actual winner, correct local perspective, no fabricated ranking |
| RESULT-02 | Shared device and nearby host/guest | Shared neutral copy; correct host and guest perspective |
| RESULT-03 | Last hazard, prank, shelter | Same accurate replay-derived outcome as journey journal |
| RESULT-04 | Final trail counts | Retained path length excluding retraced steps; no implied place or distance remaining |
| RESULT-05 | Narrow phone and enlarged text | Winner before art; stats stack when width/font scale below 300; decorative artwork hidden at font scale >=1.3 |
| RESULT-06 | Tablet and normal text | All stats and traveler statuses readable |
| RESULT-07 | Short landscape / large font | Scrollable receipt and reachable rematch, view course, main menu; check fixed header/footer cannot consume all available height |
| RESULT-08 | Long names / four players | Traveler status and name remain readable, no overlap |
| RESULT-09 | Offline rematch | Same board, seats, policies; new seed and clean state; old match unchanged |
| RESULT-10 | Nearby rematch / disconnect | Host only starts; guest receives new match; disconnected host cannot start |
| RESULT-11 | Restore finished race / reopen receipt | No duplicate completion stats; accurate outcome retained |
| RESULT-12 | Experimental fair finish | Actual winner and finish receipt, no invented rankings; QA-only rotation remains restricted |

## Source review
The current result body scrolls independently of fixed header and actions. The minimum dialog height of 260dp and fixed action rows present a possible constraint on short landscape windows or very large text; not a confirmed defect. Validate RESULT-07 before physical acceptance. Thresholds are provisional. Do not claim native visuals based on compile or JVM success.

Next: confirm outstanding CI; ENGAGE-01G consolidated source and physical gate review. Private soundtrack and signing requirements remain independent release blockers.
