---
title: "Bot mistake log"
status: approved
created: 2027-01-01
updated: 2027-01-02
---

# Mistake log

| Date | Bot | What went wrong | Fix | Proposed rule | Status |
|---|---|---|---|---|---|
| 2027-01-02 | Grok Bot (voice call + chat) | Nseet colour-coded reminder rings and knob protection with a cancel button were agreed on a voice call and later spoken about as if they were in the build, but no task or code change was ever made. Morad found the gap only when testing a second reminder. | Both features are now being built (feature/multi-reminder). Told Morad plainly they had never been built. | Never call a feature built, queued or in progress unless a task or commit exists for it; anything only discussed is "proposed, not built", and each call ends with a written recap of every agreed item and its real status. | Approved by Morad 2027-01-02 (in README standing rules) |
| 2027-01-02 | Grok Bot (voice call) | Morad said "That's exactly what I want" about the build-mode choice. The bot took it as "make B the silent default", but he wanted to be offered the choice every round. | Rule changed to ask every round (bc82d1d). | When Morad approves an option, never turn it into a silent default unless he says "default" or "don't ask again"; keep offering the choice. | Proposed, awaiting Morad |
