---
title: "Provider notes: prompt caching and batch pricing"
status: draft
created: 2027-01-02
updated: 2027-01-02
tags: [research, token-efficiency, providers]
---

# Provider notes: prompt caching and batch pricing

Checked against official provider docs on 2027-01-02. Prices are API list prices per 1M tokens in USD and change often; recheck before any paid API work. "Not published" means the provider's docs I read do not state it. These are provider notes only: the workspace rules in `_shared/bots/token-efficiency.md` stay the same for every provider.

## Comparison

| Provider | Cache type | Lifetime | Cached input discount | Write or storage cost | Batch discount | Gotcha | Source |
|---|---|---|---|---|---|---|---|
| Anthropic Claude | Opt-in: one top-level `cache_control` (automatic) or explicit breakpoints. Always on in Managed Agents. | 5 min by default, refreshed free on each hit; optional 1 hour | 90% off (0.1x); 95% off on Opus/Sonnet 5.5 and 5.6; 97.5% off on Fable/Mythos 5.1 and 5.2 | Write 1.25x base input (5 min) or 2x (1 hour) | 50% | Writes cost more than normal input, so a prefix must be reused to pay off. Minimum 512 or 1,024 tokens by model. | [Prompt caching](https://platform.claude.com/docs/en/build-with-claude/prompt-caching), [Pricing](https://platform.claude.com/docs/en/about-claude/pricing), [Batch](https://platform.claude.com/docs/en/build-with-claude/batch-processing) |
| OpenAI | Automatic, on by default | GPT-5.6 and later: minimum 30 min (default) or 12 hours. Earlier models: about 5–10 min idle, or up to 24 hours with extended retention | 90% off (0.1x) on GPT-5.6 and later; 95% off on GPT-6.1–6.3 Astra/Sol/Terra | GPT-5.6 and later: write 1.25x (30 min) or 2.5x (12 hours). Earlier models: no write charge | 50% | On GPT-6.2 and later, top-level `instructions` are appended after input and billed uncached; put reusable instructions in the first developer message. | [Prompt caching](https://developers.openai.com/api/docs/guides/prompt-caching), [Batch](https://developers.openai.com/api/docs/guides/batch) |
| Google Gemini | Implicit, on by default. Gemini 4 supports implicit only; explicit caches remain on Gemini 3 and 2.5 | Implicit: best effort, up to 24 hours in memory; Gemini 4 may keep evicted prefixes on SSD up to 12 hours. From 2027-01-12: default minimum 5 min on Gemini 4. Explicit (older models): TTL you set, default 1 hour | 95% off on Gemini 4; 90% off on Gemini 3 and 2.5 | Implicit: no storage fee; writes free today, 1.25x on Gemini 4 from 2027-01-12 (can opt out per request). Explicit: storage per token-hour (e.g. $1.00 per 1M tokens per hour on Gemini 3.8 Flash and 2.5 Flash) | 50% | Minimum 4,096 tokens on Gemini 4. `thinking_level` is serialized first, so changing it breaks the whole cache. Batch rejects `cache_control`. | [Context caching](https://ai.google.dev/gemini-api/docs/caching), [Pricing](https://ai.google.dev/gemini-api/docs/pricing), [Batch](https://ai.google.dev/gemini-api/docs/batch-api) |
| xAI Grok | Automatic; set `prompt_cache_key` or `x-grok-conv-id` to route to the same server | Not published; entries can be evicted at any time | 75% off on Grok 4.7 and 4.6 ($0.50 vs $2.00); 85% on Grok 4.5; 84% on Grok 4.3; 90% on Grok 5 beta | No separate write price listed | 20% on listed Grok 4.x models; none on models not listed | Hits are not guaranteed; keep the start of the prompt unchanged. | [Pricing](https://docs.x.ai/developers/pricing), [Best practices](https://docs.x.ai/developers/advanced-api-usage/prompt-caching/best-practices) |
| DeepSeek | Automatic disk cache, on by default, no code changes | Cleared when unused, "usually within a few hours to a few days" | About 98% off on deepseek-flash ($0.003 vs $0.15 off-peak); about 97% off on deepseek-v4-pro ($0.022 vs $0.66 off-peak) | No separate write or storage price listed | Not published | A hit needs a full match of a stored prefix unit; a shared prefix seen in two requests is stored, so the third can hit. Best effort. Off-peak rates are half of peak. | [Context caching](https://api-docs.deepseek.com/guides/kv_cache/), [Pricing](https://api-docs.deepseek.com/quick_start/pricing) |
| NVIDIA NIM | Self-hosted prefix caching (vLLM/SGLang) via `--enable-prefix-caching` | Not published (held in GPU memory) | Not applicable: self-hosted, paid in GPU time, not per token | Not applicable | Not published | Whether prefix caching is on by default depends on the image/profile; check it. Hosted build.nvidia.com token and cache pricing: not published in what I could read. | [NIM advanced configuration](https://docs.nvidia.com/nim/large-language-models/latest/reference/advanced-configuration.md) |
| Mistral | Prefix cache; `prompt_cache_key` raises hit chance | Not published | 90% off for most models (cached = 10% of input price) | Not published | 50% | Cache works in 64-token blocks; prompts under 64 tokens never hit. | [Prompt caching](https://docs.mistral.ai/inference/conversations/advanced/prompt-caching), [Batch](https://docs.mistral.ai/inference/batch-processing) |
| Meta Llama via hosts | Groq, Together, Fireworks: automatic, on by default | Groq: expires after 2 hours unused. Together: about 1 hour, best effort. Fireworks: not published | Groq 50%; Fireworks 50% default, varies by model; Together: model-specific cached rate | Groq: none. Together: no write charge. Fireworks: not published | Groq 50% (does not stack with caching) | Hosts differ; check the host's page. | [Groq caching](https://console.groq.com/docs/prompt-caching), [Groq batch](https://console.groq.com/docs/batch), [Together](https://docs.together.ai/docs/prompt-caching), [Fireworks](https://docs.fireworks.ai/guides/prompt-caching) |

## What differs, and the tweak

- **Paid cache writes (Anthropic, OpenAI GPT-5.6+, Gemini 4 from 2027-01-12):** writing costs 1.25x or more, so a one-off prompt that is cached and never reused costs extra. Fresh, short runs still win; turn writes off for prompts that will not repeat (Gemini offers `cache_control: {mode: "off"}`).
- **Short lifetimes (Anthropic 5 min, Gemini 4 minimum 5 min from 2027-01-12):** runs spaced far apart lose the cache. Fresh runs with tiny state files do not depend on the cache surviving between runs.
- **Gemini explicit caches:** only on Gemini 3 and 2.5, with storage fees. Gemini 4 is implicit only; keep the prefix stable instead of managing caches.
- **Gemini 4 order:** `thinking_level` comes first; set it once per session.
- **DeepSeek:** fully automatic disk cache; no setting needed. Stable prefixes still matter because hits need a full prefix-unit match.
- **xAI:** set a stable `prompt_cache_key`; batch discount is 20%, not 50%.
- **OpenAI GPT-6.2+:** reusable instructions go in the first developer message, not top-level `instructions`.
- **NVIDIA NIM:** self-hosted; savings show as GPU throughput, and prefix caching is a server flag.
- **DeepSeek off-peak:** half price outside peak hours (peak 01:00–04:00 and 06:00–10:00 UTC, Mon–Fri), so non-urgent jobs can run off-peak.

## Recommendation

The rules stay the same on every provider: fresh runs from a static instructions file plus a tiny state file, stable content first, logs to files, on-demand tools, event-driven runs, few subagents, capped retries. Only this provider-notes section changes when a provider changes its caching or prices.

## Not verified

- xAI cache lifetime and write price: not published.
- Mistral cache lifetime and write price: not published.
- DeepSeek batch discount: not published.
- NVIDIA hosted API (build.nvidia.com) token and cached-token pricing, and NIM batch: not published or not readable.
- Fireworks cache lifetime and write cost: not published.
