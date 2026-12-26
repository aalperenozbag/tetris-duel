# Final demo checklist

- [ ] Open the project in NetBeans with JDK 17+. Clean and Build, then Run.
- [ ] Check Play, How to play and Exit in the home menu; Play opens exactly Easy, Battle and Master Battle.
- [ ] Select a mode, confirm both boards wait until Start round, then start.
- [ ] Test both players' movement, rotation, soft/hard drops and Hold together.
- [ ] Hold twice on one active piece; second press must do nothing. After lock, swap again.
- [ ] Verify Ghost landing matches hard drop; confirm rotation near a wall.
- [ ] Easy: clear rows, verify no incoming attacks; after 10 lines check speed.
- [ ] Battle: clear two, three and four rows; check opponent's queued 1/2/4 rows.
- [ ] Use a clearing lock to cancel incoming rows; verify remaining obstacle holes.
- [ ] Master: consecutive clearing locks increase attacks, a non-clearing lock resets combo.
- [ ] Verify one player's loss ends the round; check winner/loser overlays, play next Master round and verify retained wins.
- [ ] Verify two Master wins finish match; Restart resets boards, queues and wins.
- [ ] Press P and Pause/Resume: both boards freeze and resume. Escape returns to menu.
- [ ] Resize/scale system configuration if the fixed window exceeds the desktop.
- [ ] Focus another window while holding a key; confirm automatic pause, resume, and verify the key does not stick.
- [ ] Test physical keyboard rollover (e.g. A + Left + Shift); some keyboards cannot detect all combinations.
- [ ] Complete a match; verify the winner, Play again, and the scoreboard reset.
- [ ] Run EngineTests and confirm PASS.
