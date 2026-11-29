# HouseKeeper: working agreement

These rules apply to every change in this repo, however small.

## 1. Sources of truth, in priority order

1. **The design**: `design/prototype.html`, `design/design-system.html`, `design/hk.css` and `design/hk-cylinder.js`.
   - This is the source of truth for UI, layout, copy, states and interactions.
   - Open the screen you're building with `design/prototype.html#<key>` (keys are in `progress.md`) and match it.
2. **The spec**: `HouseKeeper-Feature-Spec.md`.
   - This guides scope, behaviour, priorities and the "why".
   - Use it for anything the prototype doesn't show: data rules, sync, backend, notifications, Play Store.
3. **Existing code**: reuse its logic (projection engine, OCR, gas model, repositories) and restyle it to match the design. Don't rewrite working logic just to restyle.

**When the sources disagree:**
- The prototype wins on look and behaviour. The spec wins on scope and rules.
- If the conflict matters, stop and ask the user or consult `/advisor`. Record the outcome in `memory.md`.
- Never edit the design files just to make them match the code. A design change is its own decision: update the prototype first, log it in `memory.md`, then build it.

## 2. Before any work (mandatory)

1. Read `memory.md` for decisions, conventions, gas model facts and repo quirks.
2. Read `progress.md`. Find the row you're working on, its prototype key and its Compose target, and check it isn't ⛔ blocked. If the work has no row, add one.
3. Run `git status`. Never stage, stash, discard or reformat local changes that aren't part of your task.

## 3. While working

- **Use the `/gitflow` skill for every change.**
  - Branch from `develop` as `feature/` or `chore/`.
  - Write Conventional Commits with a what/why body.
  - Open a PR into `develop`.
  - Never commit straight to `main` or `develop`. Don't merge, force-push or delete branches unless the user asks.
- **Repo quirks:**
  - `gh` defaults to the upstream repo, so always pass `--repo ratjatjimalatji/HouseKeeper---Android-Utility-App`.
  - Issues are disabled on the fork, so put the problem statement and acceptance criteria in the PR description.
- **Use the design tokens** (`HkColors`, `HkType` and the shape and spacing values mapped from `design/hk.css`). Don't hard-code colours, sizes or one-off styles.
  - If a component exists in `design-system.html`, build that component and reuse it.
- **Build every state the prototype shows:** empty, loading, error and offline. A screen isn't done without them.
- **Stage files by path.** Never use `git add -A`.

## 4. Keep memory.md and progress.md current (always, in the same PR)

- **`progress.md`**
  - Update the status (⬜ → 🟡 → ✅) and the PR number for every feature, fix or partial step.
  - Add rows for work you discover along the way.
  - Add a line to the change log.
- **`memory.md`**
  - Record every new decision, convention, gotcha or changed fact (gas model, design rule, repo quirk), and add a line to the decision log.
  - Fix anything in it that has become wrong.
- **A PR that doesn't update these files isn't finished.** If genuinely nothing changed, say so in the PR description.

## 5. When to consult `/advisor`

- Before architecture or data-model changes: Room schema and migrations, the sync/outbox design, repository interfaces, API contracts.
- When the prototype and the spec conflict, or a design decision would change.
- Before irreversible or high-risk steps: the package or applicationId rename, Play Store or signing config, migrations that drop data, any force operation.
- When you're stuck after two failed attempts, or choosing between approaches with real trade-offs (for example, Canvas vs. SVG, or Room vs. remote-first).
- Record the advice and the final decision in `memory.md`.

## 6. Definition of done

- [ ] Matches `design/prototype.html#<key>` and the components in `design-system.html`, including empty, loading, error and offline states.
- [ ] Behaviour follows `HouseKeeper-Feature-Spec.md`.
- [ ] `./gradlew assembleDebug` passes, and tests are added or updated where tests exist.
- [ ] `progress.md` and `memory.md` are updated.
- [ ] A PR into `develop` is opened via `/gitflow`, with test steps.
