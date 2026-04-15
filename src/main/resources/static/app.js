const state = {
    info: null,
    config: null,
    decisions: [],
    events: [],
    health: null,
    lastRequest: null,
    lastResponse: null,
    lastEvent: null,
    lastHeaders: null,
    currentPreset: "clean"
};

const elements = {};

const presetCatalog = {
    clean: {
        note: "Known device, local country, small amount. This should stay safely below the review threshold.",
        build: () => ({
            transactionId: generateTransactionId("tx-clean"),
            userId: "user-55",
            amount: 2500,
            currency: "ARS",
            merchantId: "MERC-01",
            channel: "WEB",
            country: "AR",
            deviceId: "dev-001",
            ipAddress: "192.168.0.10",
            customerType: "STANDARD"
        })
    },
    review: {
        note: "New device plus high amount should push the transaction into manual review territory.",
        build: () => ({
            transactionId: generateTransactionId("tx-review"),
            userId: "user-review",
            amount: 250000,
            currency: "ARS",
            merchantId: "MERC-01",
            channel: "WEB",
            country: "AR",
            deviceId: "dev-review-new",
            ipAddress: "192.168.0.10",
            customerType: "STANDARD"
        })
    },
    reject: {
        note: "High amount, foreign country, and blacklisted IP should drive an immediate reject decision.",
        build: () => ({
            transactionId: generateTransactionId("tx-reject"),
            userId: "user-risky",
            amount: 250000,
            currency: "ARS",
            merchantId: "MERC-77",
            channel: "APP",
            country: "BR",
            deviceId: "dev-risky",
            ipAddress: "10.10.10.10",
            customerType: "STANDARD"
        })
    },
    ata: {
        note: "ATA customers take the documentary branch first. Missing the required flag should trigger review.",
        build: () => ({
            transactionId: generateTransactionId("tx-ata"),
            userId: "user-ata",
            amount: 1800,
            currency: "ARS",
            merchantId: "MERC-01",
            channel: "WEB",
            country: "AR",
            deviceId: "dev-ata-new",
            ipAddress: "192.168.0.44",
            customerType: "ATA",
            documentFlags: {
                ATA_DOCUMENTATION: false
            }
        })
    },
    velocity: {
        note: "Use the dedicated button to seed three warmups and then fire a fourth transaction that triggers velocity + amount.",
        build: () => ({
            transactionId: generateTransactionId("tx-velocity"),
            userId: "velocity-user",
            amount: 130000,
            currency: "ARS",
            merchantId: "MERC-01",
            channel: "APP",
            country: "AR",
            deviceId: "velocity-device",
            ipAddress: "192.168.0.66",
            customerType: "STANDARD"
        })
    }
};

document.addEventListener("DOMContentLoaded", () => {
    cacheElements();
    bindEvents();
    applyPreset("clean");
    refreshDashboard(true);
});

function cacheElements() {
    const ids = [
        "evaluation-form",
        "fresh-id-button",
        "transactionId",
        "userId",
        "amount",
        "currency",
        "merchantId",
        "channel",
        "country",
        "deviceId",
        "ipAddress",
        "customerType",
        "ataDocumentation",
        "document-panel",
        "evaluate-button",
        "velocity-button",
        "replay-button",
        "conflict-button",
        "request-meta",
        "scenario-note",
        "result-empty",
        "result-content",
        "inspection-context",
        "decision-pill",
        "decision-rationale",
        "risk-score",
        "score-bar-fill",
        "result-transaction-id",
        "result-evaluated-at",
        "result-latency",
        "result-config",
        "result-flow",
        "result-correlation-id",
        "result-trace-id",
        "reasons-list",
        "rule-trace-body",
        "flow-trace-list",
        "event-meta",
        "raw-response",
        "raw-event",
        "refresh-dashboard-button",
        "refresh-config-button",
        "health-status",
        "health-detail",
        "latency-p50",
        "latency-p95",
        "latency-p99",
        "decision-mix",
        "slowest-rule",
        "slowest-rule-detail",
        "top-rules",
        "decisions-body",
        "events-body",
        "decisions-meta",
        "events-meta",
        "review-threshold",
        "reject-threshold",
        "config-version",
        "config-flow-version",
        "rule-grid",
        "flow-map"
    ];

    for (const id of ids) {
        elements[id] = document.getElementById(id);
    }
}

function bindEvents() {
    elements["evaluation-form"].addEventListener("submit", handleEvaluateSubmit);
    elements["fresh-id-button"].addEventListener("click", () => {
        elements.transactionId.value = generateTransactionId(`tx-${state.currentPreset}`);
        updateRequestMeta("Fresh transaction id generated.");
    });
    elements["replay-button"].addEventListener("click", handleReplay);
    elements["conflict-button"].addEventListener("click", handleConflict);
    elements["velocity-button"].addEventListener("click", handleVelocityScenario);
    elements["refresh-dashboard-button"].addEventListener("click", () => refreshDashboard(false));
    elements["refresh-config-button"].addEventListener("click", () => loadConfiguration(false));
    elements.customerType.addEventListener("change", syncDocumentPanel);

    document.querySelectorAll("[data-preset]").forEach((button) => {
        button.addEventListener("click", () => applyPreset(button.dataset.preset));
    });

    elements["decisions-body"].addEventListener("click", async (event) => {
        const button = event.target.closest("[data-transaction-id]");
        if (!button) {
            return;
        }
        await inspectTransaction(button.dataset.transactionId);
    });

    elements["events-body"].addEventListener("click", async (event) => {
        const button = event.target.closest("[data-event-id]");
        if (!button) {
            return;
        }
        await inspectEvent(button.dataset.eventId);
    });
}

function applyPreset(presetKey) {
    state.currentPreset = presetKey;
    const preset = presetCatalog[presetKey];
    populateForm(preset.build());
    elements["scenario-note"].textContent = preset.note;

    document.querySelectorAll("[data-preset]").forEach((button) => {
        button.classList.toggle("active", button.dataset.preset === presetKey);
    });

    updateRequestMeta(`Preset loaded: ${labelForPreset(presetKey)}.`);
}

function populateForm(payload) {
    elements.transactionId.value = payload.transactionId ?? "";
    elements.userId.value = payload.userId ?? "";
    elements.amount.value = payload.amount ?? "";
    elements.currency.value = payload.currency ?? "ARS";
    elements.merchantId.value = payload.merchantId ?? "MERC-01";
    elements.channel.value = payload.channel ?? "WEB";
    elements.country.value = payload.country ?? "AR";
    elements.deviceId.value = payload.deviceId ?? "";
    elements.ipAddress.value = payload.ipAddress ?? "";
    elements.customerType.value = payload.customerType ?? "STANDARD";
    elements.ataDocumentation.checked = Boolean(payload.documentFlags?.ATA_DOCUMENTATION);
    syncDocumentPanel();
}

function syncDocumentPanel() {
    const isAta = elements.customerType.value === "ATA";
    elements["document-panel"].classList.toggle("hidden", !isAta);
}

async function handleEvaluateSubmit(event) {
    event.preventDefault();
    const payload = collectFormPayload();
    await submitEvaluation(payload, {
        render: true,
        refresh: true,
        context: "Fresh evaluation completed."
    });
}

async function handleReplay() {
    const payload = state.lastRequest ?? collectFormPayload();
    await submitEvaluation(payload, {
        render: true,
        refresh: true,
        context: "Replay returned the persisted outcome for the same transaction payload."
    });
}

async function handleConflict() {
    const basePayload = state.lastRequest ?? collectFormPayload();
    const conflictingPayload = {
        ...basePayload,
        amount: Number(basePayload.amount) + 1
    };

    await submitEvaluation(conflictingPayload, {
        render: true,
        refresh: false,
        context: "Conflict check executed."
    });
}

async function handleVelocityScenario() {
    const suffix = shortId();
    const shared = {
        userId: `velocity-user-${suffix}`,
        currency: "ARS",
        merchantId: "MERC-01",
        channel: "APP",
        country: "AR",
        deviceId: `velocity-device-${suffix}`,
        ipAddress: "192.168.0.66",
        customerType: "STANDARD"
    };

    const warmups = [1, 2, 3].map((index) => ({
        ...shared,
        transactionId: generateTransactionId(`tx-velocity-warm-${index}`),
        amount: 2500 + index
    }));

    const finalPayload = {
        ...shared,
        transactionId: generateTransactionId("tx-velocity-final"),
        amount: 130000
    };

    setBusy(true, "Running warmups for the rapid repeat rule...");

    try {
        for (const payload of warmups) {
            await performEvaluationRequest(payload);
        }

        populateForm(finalPayload);
        updateRequestMeta("Velocity warmups stored. Executing the fourth transaction now.");

        const result = await performEvaluationRequest(finalPayload);
        state.lastRequest = finalPayload;
        state.lastResponse = result.data;
        state.lastHeaders = result.headers;
        state.lastEvent = await fetchLatestTransactionEvent(finalPayload.transactionId);
        renderResult("Velocity scenario completed. The fourth transaction crossed amount + rapid repeat.");
        await refreshDashboard(true);
    } catch (error) {
        renderError(error, "Velocity scenario failed.");
    } finally {
        setBusy(false);
    }
}

async function submitEvaluation(payload, options) {
    const settings = {
        render: true,
        refresh: true,
        context: "Evaluation completed.",
        ...options
    };

    setBusy(true, settings.context);

    try {
        const result = await performEvaluationRequest(payload);
        state.lastRequest = payload;
        state.lastResponse = result.data;
        state.lastHeaders = result.headers;
        state.lastEvent = await fetchLatestTransactionEvent(payload.transactionId);

        if (settings.render) {
            renderResult(settings.context);
        }

        if (settings.refresh) {
            await refreshDashboard(true);
        }
    } catch (error) {
        if (settings.render) {
            renderError(error, settings.context);
        }
    } finally {
        setBusy(false);
    }
}

async function performEvaluationRequest(payload) {
    const correlationId = `ui-${shortId()}-${Date.now().toString(36)}`;
    const response = await fetch("/api/v1/fraud/evaluate", {
        method: "POST",
        headers: {
            "Content-Type": "application/json",
            "X-Correlation-Id": correlationId
        },
        body: JSON.stringify(payload)
    });

    const data = await parseJson(response);
    const headers = {
        correlationId: response.headers.get("X-Correlation-Id"),
        traceId: response.headers.get("X-Trace-Id")
    };

    if (!response.ok) {
        throw {
            status: response.status,
            data,
            headers
        };
    }

    return {data, headers};
}

async function refreshDashboard(quiet) {
    setBusy(true, quiet ? "Refreshing dashboard..." : "Refreshing dashboard data...");

    try {
        await Promise.all([
            loadApiInfo(),
            loadConfiguration(true),
            loadHealth(),
            loadRecentDecisions(),
            loadRecentEvents()
        ]);
        renderOperationalSnapshotSafe();
        if (!quiet) {
            updateRequestMeta("Dashboard refreshed from live endpoints.");
        }
    } catch (error) {
        updateRequestMeta("Dashboard refresh hit an error. The API may still be warming up.", true);
    } finally {
        setBusy(false);
    }
}

async function loadApiInfo() {
    state.info = await fetchJson("/api/v1/info");
}

async function loadConfiguration(quiet) {
    state.config = await fetchJson("/api/v1/fraud/configuration/active");
    renderConfiguration();
    if (!quiet) {
        updateRequestMeta(`Configuration v${state.config.configurationVersion} refreshed.`);
    }
}

async function loadHealth() {
    state.health = await fetchJson("/actuator/health");
}

async function loadRecentDecisions() {
    const page = await fetchJson("/api/v1/fraud/decisions?page=0&size=8");
    state.decisions = page.items ?? [];
    renderDecisionTable();
}

async function loadRecentEvents() {
    const page = await fetchJson("/api/v1/fraud/events?page=0&size=8");
    state.events = page.items ?? [];
    renderEventTable();
}

async function fetchLatestTransactionEvent(transactionId) {
    try {
        return await fetchJson(`/api/v1/fraud/transactions/${encodeURIComponent(transactionId)}/latest-event`);
    } catch (error) {
        return null;
    }
}

async function inspectTransaction(transactionId) {
    setBusy(true, `Loading stored decision for ${transactionId}...`);
    try {
        state.lastResponse = await fetchJson(`/api/v1/fraud/decisions/${encodeURIComponent(transactionId)}`);
        state.lastEvent = await fetchLatestTransactionEvent(transactionId);
        state.lastHeaders = {
            correlationId: eventCorrelationId(state.lastEvent),
            traceId: eventTraceId(state.lastEvent)
        };
        renderResult("Loaded persisted transaction history from storage.");
    } catch (error) {
        renderError(error, `Could not load transaction ${transactionId}.`);
    } finally {
        setBusy(false);
    }
}

async function inspectEvent(eventId) {
    setBusy(true, `Loading outbox event ${eventId}...`);
    try {
        const event = await fetchJson(`/api/v1/fraud/events/${encodeURIComponent(eventId)}`);
        state.lastEvent = event;
        state.lastResponse = responseFromEvent(event);
        state.lastHeaders = {
            correlationId: eventCorrelationId(event),
            traceId: eventTraceId(event)
        };
        renderResult("Loaded the stored outbox envelope for inspection.");
    } catch (error) {
        renderError(error, `Could not load event ${eventId}.`);
    } finally {
        setBusy(false);
    }
}

function renderResult(contextMessage) {
    const response = state.lastResponse;
    if (!response) {
        return;
    }

    const eventPayload = extractEventPayload(state.lastEvent);
    const reviewThreshold = eventPayload?.reviewThreshold ?? state.config?.thresholds?.reviewThreshold ?? 40;
    const rejectThreshold = eventPayload?.rejectThreshold ?? state.config?.thresholds?.rejectThreshold ?? 70;

    elements["result-empty"].hidden = true;
    elements["result-content"].hidden = false;
    elements["inspection-context"].textContent = contextMessage;
    elements["result-transaction-id"].textContent = response.transactionId;
    elements["result-evaluated-at"].textContent = formatDate(response.evaluatedAt);
    elements["result-latency"].textContent = `${response.evaluationTimeMs ?? "-"} ms`;
    elements["result-config"].textContent = `Config v${response.configurationVersion ?? "-"}`;
    elements["result-flow"].textContent = `${response.flowId ?? "-"} / flow v${response.flowVersion ?? "-"}`;
    elements["result-correlation-id"].textContent = state.lastHeaders?.correlationId ?? "-";
    elements["result-trace-id"].textContent = state.lastHeaders?.traceId ?? "-";
    elements["risk-score"].textContent = response.riskScore ?? 0;
    elements["score-bar-fill"].style.width = `${Math.min(Number(response.riskScore ?? 0), 100)}%`;

    const decision = String(response.decision ?? "UNKNOWN").toUpperCase();
    elements["decision-pill"].textContent = decision;
    elements["decision-pill"].className = `decision-pill ${decision.toLowerCase()}`;
    elements["decision-rationale"].textContent = buildDecisionNarrative(response.riskScore, reviewThreshold, rejectThreshold);

    renderReasonList(response.reasons ?? []);
    renderRuleTrace(eventPayload?.ruleEvaluations ?? []);
    renderFlowTraceCards(eventPayload?.decisionFlowTrace?.steps ?? []);
    renderEventMeta(state.lastEvent);

    elements["raw-response"].textContent = prettyJson(response);
    elements["raw-event"].textContent = state.lastEvent ? prettyJson(state.lastEvent) : "No stored event found for this transaction yet.";
}

function renderReasonList(reasons) {
    if (!reasons.length) {
        elements["reasons-list"].innerHTML = '<span class="chip">No risk reasons triggered</span>';
        return;
    }

    elements["reasons-list"].innerHTML = reasons
        .map((reason) => `<span class="chip reason">${escapeHtml(reason)}</span>`)
        .join("");
}

function renderRuleTrace(ruleEvaluations) {
    if (!ruleEvaluations.length) {
        elements["rule-trace-body"].innerHTML = `
            <tr>
                <td colspan="5">No rule trace available for this view yet.</td>
            </tr>
        `;
        return;
    }

    elements["rule-trace-body"].innerHTML = ruleEvaluations
        .map((trace) => `
            <tr>
                <td>${escapeHtml(trace.reasonCode)}</td>
                <td>${trace.matched ? "Yes" : "No"}</td>
                <td>${trace.weight}</td>
                <td>${trace.contributedScore}</td>
                <td>${formatLatencyMicros(trace.executionTimeMicros)}</td>
            </tr>
        `)
        .join("");
}

function renderFlowTrace(steps) {
    if (!steps.length) {
        elements["flow-trace-list"].innerHTML = '<div class="timeline-item"><strong>No flow trace available</strong><small>The stored event did not include trace steps.</small></div>';
        return;
    }

    elements["flow-trace-list"].innerHTML = steps
        .map((step) => {
            const details = Object.entries(step.details ?? {})
                .map(([key, value]) => `${key}: ${value}`)
                .join(" · ");

            return `
                <article class="timeline-item">
                    <strong>${escapeHtml(step.nodeId)} · ${escapeHtml(step.nodeType)}</strong>
                    <small>${escapeHtml(step.outcome ?? "NO_OUTCOME")}${details ? ` · ${escapeHtml(details)}` : ""}</small>
                </article>
            `;
        })
        .join("");
}

function renderEventMeta(event) {
    if (!event) {
        elements["event-meta"].innerHTML = "<p>No outbox event found yet.</p>";
        return;
    }

    elements["event-meta"].innerHTML = `
        <div class="event-meta-list">
            <span class="meta-pill">${escapeHtml(event.eventType)}</span>
            <span class="meta-pill">${escapeHtml(event.publicationStatus)}</span>
            <span class="meta-pill">eventId: ${escapeHtml(event.eventId)}</span>
            <span class="meta-pill">attempts: ${escapeHtml(String(event.publishAttempts))}</span>
        </div>
    `;
}

function renderOperationalSnapshot() {
    const healthStatus = state.health?.status ?? "UNKNOWN";
    elements["health-status"].textContent = healthStatus;
    elements["health-detail"].textContent = healthStatus === "UP"
        ? "Actuator is reporting the service as healthy."
        : "Health endpoint returned a non-UP status.";

    const latencies = state.decisions
        .map((decision) => Number(decision.evaluationTimeMs))
        .filter((value) => Number.isFinite(value))
        .sort((left, right) => left - right);

    elements["latency-p50"].textContent = formatMs(percentile(latencies, 0.5));
    elements["latency-p95"].textContent = formatMs(percentile(latencies, 0.95));
    elements["latency-p99"].textContent = formatMs(percentile(latencies, 0.99));

    const decisionCounts = countBy(state.decisions, (decision) => decision.decision);
    elements["decision-mix"].textContent = [
        `A ${decisionCounts.APPROVE ?? 0}`,
        `R ${decisionCounts.REVIEW ?? 0}`,
        `X ${decisionCounts.REJECT ?? 0}`
    ].join(" / ");

    const ruleStats = buildRuleInsights(state.events);
    if (ruleStats.slowestRule) {
        elements["slowest-rule"].textContent = `${ruleStats.slowestRule.reasonCode}`;
        elements["slowest-rule-detail"].textContent = `${formatMicros(ruleStats.slowestRule.executionTimeMicros)} in recent history`;
    } else {
        elements["slowest-rule"].textContent = "-";
        elements["slowest-rule-detail"].textContent = "No rule timing history yet";
    }

    const topRuleEntries = Object.entries(ruleStats.triggerCounts)
        .sort((left, right) => right[1] - left[1])
        .slice(0, 6);

    elements["top-rules"].innerHTML = topRuleEntries.length
        ? topRuleEntries
            .map(([rule, count]) => `<span class="chip top-rule">${escapeHtml(rule)} · ${count}</span>`)
            .join("")
        : '<span class="chip">No triggered rules in the current sample.</span>';
}

function renderDecisionTable() {
    if (!state.decisions.length) {
        elements["decisions-body"].innerHTML = `
            <tr>
                <td colspan="5">No decisions stored yet.</td>
            </tr>
        `;
        elements["decisions-meta"].textContent = "0 stored decisions";
        return;
    }

    elements["decisions-meta"].textContent = `${state.decisions.length} recent decisions`;
    elements["decisions-body"].innerHTML = state.decisions
        .map((decision) => `
            <tr>
                <td>
                    <button class="table-link" type="button" data-transaction-id="${escapeHtml(decision.transactionId)}">
                        ${escapeHtml(decision.transactionId)}
                    </button>
                </td>
                <td>${renderDecisionBadge(decision.decision)}</td>
                <td>${decision.riskScore}</td>
                <td>${escapeHtml((decision.reasons ?? []).join(", ") || "None")}</td>
                <td>${decision.evaluationTimeMs} ms</td>
            </tr>
        `)
        .join("");
}

function renderEventTable() {
    if (!state.events.length) {
        elements["events-body"].innerHTML = `
            <tr>
                <td colspan="5">No events stored yet.</td>
            </tr>
        `;
        elements["events-meta"].textContent = "0 outbox events";
        return;
    }

    elements["events-meta"].textContent = `${state.events.length} recent outbox events`;
    elements["events-body"].innerHTML = state.events
        .map((event) => `
            <tr>
                <td>
                    <button class="table-link" type="button" data-event-id="${escapeHtml(event.eventId)}">
                        ${escapeHtml(event.eventId)}
                    </button>
                </td>
                <td>${escapeHtml(event.aggregateId)}</td>
                <td>${escapeHtml(event.publicationStatus)}</td>
                <td>${escapeHtml(event.eventType)} v${event.eventVersion}</td>
                <td>${escapeHtml(String(event.publishAttempts))}</td>
            </tr>
        `)
        .join("");
}

function renderConfiguration() {
    if (!state.config) {
        return;
    }

    elements["review-threshold"].textContent = state.config.thresholds.reviewThreshold;
    elements["reject-threshold"].textContent = state.config.thresholds.rejectThreshold;
    elements["config-version"].textContent = `v${state.config.configurationVersion}`;
    elements["config-flow-version"].textContent = `${state.config.flow.flowId} / v${state.config.flow.flowVersion}`;

    elements["rule-grid"].innerHTML = (state.config.rules ?? [])
        .map((rule) => `
            <article class="rule-tile">
                <div class="rule-tile-top">
                    <strong class="rule-title">${escapeHtml(rule.reasonCode)}</strong>
                    <span class="meta-pill rule-status ${rule.enabled ? "good" : "bad"}">${rule.enabled ? "Enabled" : "Disabled"}</span>
                </div>
                <div class="rule-detail-list">
                    <span class="meta-pill rule-detail">Weight ${rule.weight}</span>
                    ${Object.entries(rule.parameters ?? {})
                        .map(([key, value]) => `<span class="meta-pill rule-detail">${escapeHtml(key)} = ${escapeHtml(value)}</span>`)
                        .join("")}
                </div>
            </article>
        `)
        .join("");

    elements["flow-map"].innerHTML = (state.config.flow.nodes ?? [])
        .map((node) => renderFlowNode(node))
        .join("");
}

function renderFlowNode(node) {
    const sections = [];
    const routes = [];

    if (node.condition) {
        sections.push(renderFlowSection(
            "Condition",
            `<span class="meta-pill flow-detail-chip">If ${escapeHtml(formatTraceKey(node.condition.type))} = ${escapeHtml(formatTraceValue(node.condition.expectedValue))}</span>`
        ));
    }

    if (node.rules?.length) {
        sections.push(renderFlowSection(
            `Rules (${node.rules.length})`,
            node.rules
                .map((rule) => `<span class="meta-pill flow-rule-chip" title="${escapeHtml(rule)}">${escapeHtml(formatTraceKey(rule))}</span>`)
                .join(""),
            "flow-chip-list flow-rule-list"
        ));
    }

    if (node.onTrueNodeId) {
        routes.push(`<span class="meta-pill flow-route-chip true">True -> ${escapeHtml(node.onTrueNodeId)}</span>`);
    }

    if (node.onFalseNodeId) {
        routes.push(`<span class="meta-pill flow-route-chip false">False -> ${escapeHtml(node.onFalseNodeId)}</span>`);
    }

    if (node.nextNodeId) {
        routes.push(`<span class="meta-pill flow-detail-chip">Next: ${escapeHtml(node.nextNodeId)}</span>`);
    }

    if (routes.length) {
        sections.push(renderFlowSection("Routing", routes.join("")));
    }

    if (node.decisionStrategy) {
        sections.push(renderFlowSection(
            "Decision",
            `<span class="meta-pill flow-detail-chip">Strategy: ${escapeHtml(formatTraceKey(node.decisionStrategy))}</span>`
        ));
    }

    return `
        <article class="flow-node ${node.rules?.length >= 4 ? "flow-node-emphasis" : ""}">
            <header class="flow-node-top">
                <strong class="flow-title">${escapeHtml(node.nodeId)}</strong>
                <span class="meta-pill flow-node-type" title="${escapeHtml(node.nodeType)}">${escapeHtml(formatTraceKey(node.nodeType))}</span>
            </header>
            <div class="flow-sections">
                ${sections.join("")}
            </div>
        </article>
    `;
}

function renderFlowSection(label, content, listClass = "flow-chip-list") {
    return `
        <section class="flow-section">
            <span class="flow-section-label">${escapeHtml(label)}</span>
            <div class="${listClass}">${content}</div>
        </section>
    `;
}

function renderError(error, contextMessage) {
    elements["result-empty"].hidden = true;
    elements["result-content"].hidden = false;
    elements["inspection-context"].textContent = contextMessage;

    const message = error?.data?.message ?? `Request failed with status ${error?.status ?? "unknown"}`;
    const validationErrors = error?.data?.validationErrors
        ? Object.entries(error.data.validationErrors)
            .map(([field, fieldMessage]) => `${field}: ${fieldMessage}`)
            .join(" | ")
        : null;

    elements["decision-pill"].textContent = "ERROR";
    elements["decision-pill"].className = "decision-pill reject";
    elements["decision-rationale"].textContent = validationErrors ? `${message} | ${validationErrors}` : message;
    elements["risk-score"].textContent = "-";
    elements["score-bar-fill"].style.width = "0%";
    elements["result-transaction-id"].textContent = state.lastRequest?.transactionId ?? "-";
    elements["result-evaluated-at"].textContent = "Request failed";
    elements["result-latency"].textContent = "-";
    elements["result-config"].textContent = "-";
    elements["result-flow"].textContent = "-";
    elements["result-correlation-id"].textContent = error?.headers?.correlationId ?? error?.data?.correlationId ?? "-";
    elements["result-trace-id"].textContent = error?.headers?.traceId ?? error?.data?.traceId ?? "-";
    elements["reasons-list"].innerHTML = '<span class="chip">No persisted decision</span>';
    elements["rule-trace-body"].innerHTML = '<tr><td colspan="5">The request did not produce a stored rule trace.</td></tr>';
    elements["flow-trace-list"].innerHTML = '<div class="timeline-item"><strong>Evaluation aborted</strong><small>The request failed before a full decision trace was persisted.</small></div>';
    elements["event-meta"].innerHTML = "<p>No outbox event stored.</p>";
    elements["raw-response"].textContent = prettyJson(error?.data ?? {message});
    elements["raw-event"].textContent = "No stored event available.";
}

function collectFormPayload() {
    const payload = {
        transactionId: elements.transactionId.value.trim(),
        userId: elements.userId.value.trim(),
        amount: Number(elements.amount.value),
        currency: elements.currency.value.trim(),
        merchantId: elements.merchantId.value.trim(),
        channel: elements.channel.value.trim(),
        country: elements.country.value.trim(),
        deviceId: elements.deviceId.value.trim(),
        ipAddress: elements.ipAddress.value.trim(),
        customerType: elements.customerType.value
    };

    if (payload.customerType === "ATA") {
        payload.documentFlags = {
            ATA_DOCUMENTATION: elements.ataDocumentation.checked
        };
    }

    return payload;
}

async function fetchJson(url) {
    const response = await fetch(url);
    const data = await parseJson(response);
    if (!response.ok) {
        throw {
            status: response.status,
            data
        };
    }
    return data;
}

async function parseJson(response) {
    const text = await response.text();
    if (!text) {
        return {};
    }

    try {
        return JSON.parse(text);
    } catch (error) {
        return {raw: text};
    }
}

function setBusy(isBusy, message) {
    elements["evaluate-button"].disabled = isBusy;
    elements["velocity-button"].disabled = isBusy;
    elements["replay-button"].disabled = isBusy;
    elements["conflict-button"].disabled = isBusy;

    if (message) {
        updateRequestMeta(message);
    }
}

function updateRequestMeta(message, isError) {
    elements["request-meta"].textContent = message;
    elements["request-meta"].classList.toggle("status-error", Boolean(isError));
    elements["request-meta"].classList.toggle("status-success", !isError);
}

function buildRuleInsights(events) {
    const triggerCounts = {};
    let slowestRule = null;

    for (const event of events) {
        const payload = extractEventPayload(event);
        const traces = payload?.ruleEvaluations ?? [];

        for (const trace of traces) {
            if (trace.matched) {
                triggerCounts[trace.reasonCode] = (triggerCounts[trace.reasonCode] ?? 0) + 1;
            }

            if (!slowestRule || Number(trace.executionTimeMicros) > Number(slowestRule.executionTimeMicros)) {
                slowestRule = trace;
            }
        }
    }

    return {triggerCounts, slowestRule};
}

function responseFromEvent(event) {
    const payload = extractEventPayload(event);
    if (!payload) {
        return null;
    }

    return {
        transactionId: payload.transactionId,
        configurationVersion: payload.configurationVersion,
        flowId: payload.flowId,
        flowVersion: payload.flowVersion,
        decision: payload.decision,
        riskScore: payload.riskScore,
        reasons: payload.reasons,
        evaluatedAt: payload.evaluatedAt,
        evaluationTimeMs: payload.evaluationTimeMs
    };
}

function extractEventPayload(event) {
    return event?.payload?.payload ?? null;
}

function eventCorrelationId(event) {
    return event?.payload?.metadata?.correlationId ?? "-";
}

function eventTraceId(event) {
    return event?.payload?.metadata?.traceId ?? "-";
}

function buildDecisionNarrative(score, reviewThreshold, rejectThreshold) {
    const numericScore = Number(score ?? 0);

    if (numericScore >= rejectThreshold) {
        return `Score ${numericScore} crossed the reject threshold (${rejectThreshold}), so the transaction was rejected immediately.`;
    }

    if (numericScore >= reviewThreshold) {
        return `Score ${numericScore} crossed the review threshold (${reviewThreshold}) but stayed below reject (${rejectThreshold}), so the transaction was routed to manual review.`;
    }

    return `Score ${numericScore} stayed below the review threshold (${reviewThreshold}), so the transaction was approved automatically.`;
}

function renderDecisionBadge(decision) {
    const label = String(decision ?? "UNKNOWN").toUpperCase();
    return `<span class="meta-pill decision-badge ${label === "APPROVE" ? "good" : label === "REVIEW" ? "warn" : "bad"}">${escapeHtml(label)}</span>`;
}

function percentile(sortedValues, ratio) {
    if (!sortedValues.length) {
        return null;
    }

    if (sortedValues.length === 1) {
        return sortedValues[0];
    }

    const index = Math.ceil(sortedValues.length * ratio) - 1;
    return sortedValues[Math.min(Math.max(index, 0), sortedValues.length - 1)];
}

function countBy(items, selector) {
    return items.reduce((accumulator, item) => {
        const key = selector(item) ?? "UNKNOWN";
        accumulator[key] = (accumulator[key] ?? 0) + 1;
        return accumulator;
    }, {});
}

function labelForPreset(presetKey) {
    return {
        clean: "Clean Checkout",
        review: "New Device Review",
        reject: "Hard Reject",
        ata: "ATA Missing Docs",
        velocity: "Velocity Review"
    }[presetKey] ?? presetKey;
}

function generateTransactionId(prefix) {
    return `${prefix}-${new Date().toISOString().replace(/[-:.TZ]/g, "").slice(0, 14)}-${shortId()}`;
}

function shortId() {
    return Math.random().toString(36).slice(2, 8);
}

function formatDate(value) {
    if (!value) {
        return "-";
    }

    const date = new Date(value);
    if (Number.isNaN(date.getTime())) {
        return value;
    }

    return date.toLocaleString();
}

function formatMs(value) {
    return value == null ? "-" : `${value} ms`;
}

function formatLatencyMicros(value) {
    return value == null ? "-" : `${value} us`;
}

function formatTraceKey(value) {
    return String(value)
        .replaceAll("_", " ")
        .replace(/([a-z0-9])([A-Z])/g, "$1 $2")
        .replace(/^./, (character) => character.toUpperCase());
}

function formatTraceValue(value) {
    return String(value)
        .replaceAll(",", ", ");
}

function renderFlowTraceCards(steps) {
    if (!steps.length) {
        elements["flow-trace-list"].innerHTML = '<div class="timeline-item"><strong>No flow trace available</strong><small>The stored event did not include trace steps.</small></div>';
        return;
    }

    elements["flow-trace-list"].innerHTML = steps
        .map((step) => {
            const detailsMarkup = Object.entries(step.details ?? {})
                .map(([key, value]) => `
                    <div class="trace-detail">
                        <span class="trace-label">${escapeHtml(formatTraceKey(key))}</span>
                        <span class="trace-value">${escapeHtml(formatTraceValue(value))}</span>
                    </div>
                `)
                .join("");

            return `
                <article class="timeline-item">
                    <strong>${escapeHtml(step.nodeId)} - ${escapeHtml(step.nodeType)}</strong>
                    <span class="timeline-outcome">${escapeHtml(step.outcome ?? "NO_OUTCOME")}</span>
                    ${detailsMarkup ? `<div class="trace-detail-grid">${detailsMarkup}</div>` : ""}
                </article>
            `;
        })
        .join("");
}

function renderOperationalSnapshotSafe() {
    const healthStatus = state.health?.status ?? "UNKNOWN";
    elements["health-status"].textContent = healthStatus;
    elements["health-detail"].textContent = healthStatus === "UP"
        ? "Actuator is reporting the service as healthy."
        : "Health endpoint returned a non-UP status.";

    const latencies = state.decisions
        .map((decision) => Number(decision.evaluationTimeMs))
        .filter((value) => Number.isFinite(value))
        .sort((left, right) => left - right);

    elements["latency-p50"].textContent = formatMs(percentile(latencies, 0.5));
    elements["latency-p95"].textContent = formatMs(percentile(latencies, 0.95));
    elements["latency-p99"].textContent = formatMs(percentile(latencies, 0.99));

    const decisionCounts = countBy(state.decisions, (decision) => decision.decision);
    elements["decision-mix"].textContent = [
        `A ${decisionCounts.APPROVE ?? 0}`,
        `R ${decisionCounts.REVIEW ?? 0}`,
        `X ${decisionCounts.REJECT ?? 0}`
    ].join(" / ");

    const ruleStats = buildRuleInsights(state.events);
    if (ruleStats.slowestRule) {
        elements["slowest-rule"].textContent = `${ruleStats.slowestRule.reasonCode}`;
        elements["slowest-rule-detail"].textContent = `${formatLatencyMicros(ruleStats.slowestRule.executionTimeMicros)} in recent history`;
    } else {
        elements["slowest-rule"].textContent = "-";
        elements["slowest-rule-detail"].textContent = "No rule timing history yet";
    }

    const topRuleEntries = Object.entries(ruleStats.triggerCounts)
        .sort((left, right) => right[1] - left[1])
        .slice(0, 6);

    elements["top-rules"].innerHTML = topRuleEntries.length
        ? topRuleEntries
            .map(([rule, count]) => `<span class="chip top-rule">${escapeHtml(rule)} - ${count}</span>`)
            .join("")
        : '<span class="chip">No triggered rules in the current sample.</span>';
}

function formatMicros(value) {
    return value == null ? "-" : `${value} μs`;
}

function prettyJson(value) {
    return JSON.stringify(value, null, 2);
}

function escapeHtml(value) {
    return String(value)
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll("\"", "&quot;")
        .replaceAll("'", "&#39;");
}
