const state = {
    info: null,
    config: null,
    adminOverview: null,
    reviewQueue: null,
    decisions: [],
    events: [],
    health: null,
    lastRequest: null,
    lastResponse: null,
    lastEvent: null,
    lastHeaders: null,
    currentPreset: "clean",
    selectedReviewTransactionId: null,
    selectedReviewItem: null,
    selectedReviewHistory: null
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
        "flow-map",
        "admin-overview-meta",
        "admin-actor-name",
        "admin-change-notes",
        "admin-review-threshold-input",
        "admin-reject-threshold-input",
        "admin-rule-editor",
        "save-config-version-button",
        "save-activate-config-button",
        "config-version-list",
        "flow-definition-json",
        "save-flow-version-button",
        "save-activate-flow-button",
        "flow-version-list",
        "configuration-audit-list",
        "refresh-reviews-button",
        "review-queue-meta",
        "review-queue-body",
        "selected-review-transaction",
        "selected-review-summary",
        "review-analyst-name",
        "review-action-type",
        "override-final-decision-field",
        "override-final-decision",
        "review-analyst-notes",
        "submit-review-action-button",
        "review-history-list"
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
    elements["refresh-config-button"].addEventListener("click", async () => {
        await Promise.all([loadConfiguration(false), loadAdminOverview(false)]);
    });
    elements["refresh-reviews-button"].addEventListener("click", () => loadManualReviewQueue(false));
    elements.customerType.addEventListener("change", syncDocumentPanel);
    elements["review-action-type"].addEventListener("change", syncReviewActionField);
    elements["save-config-version-button"].addEventListener("click", () => handleSaveConfigurationVersion(false));
    elements["save-activate-config-button"].addEventListener("click", () => handleSaveConfigurationVersion(true));
    elements["save-flow-version-button"].addEventListener("click", () => handleSaveDecisionFlowVersion(false));
    elements["save-activate-flow-button"].addEventListener("click", () => handleSaveDecisionFlowVersion(true));
    elements["submit-review-action-button"].addEventListener("click", handleSubmitReviewAction);

    document.querySelectorAll("[data-preset]").forEach((button) => {
        button.addEventListener("click", () => applyPreset(button.dataset.preset));
    });

    elements["decisions-body"].addEventListener("click", async (event) => {
        const button = event.target.closest("[data-transaction-id]");
        if (button) {
            await inspectTransaction(button.dataset.transactionId);
        }
    });

    elements["events-body"].addEventListener("click", async (event) => {
        const button = event.target.closest("[data-event-id]");
        if (button) {
            await inspectEvent(button.dataset.eventId);
        }
    });

    elements["config-version-list"].addEventListener("click", async (event) => {
        const button = event.target.closest("[data-activate-config-version]");
        if (button) {
            await handleActivateConfigurationVersion(Number(button.dataset.activateConfigVersion));
        }
    });

    elements["flow-version-list"].addEventListener("click", async (event) => {
        const button = event.target.closest("[data-activate-flow-version]");
        if (button) {
            await handleActivateFlowVersion(button.dataset.flowId, Number(button.dataset.activateFlowVersion));
        }
    });

    elements["review-queue-body"].addEventListener("click", async (event) => {
        const button = event.target.closest("[data-review-transaction-id]");
        if (button) {
            await selectReviewTransaction(button.dataset.reviewTransactionId);
        }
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

function syncReviewActionField() {
    elements["override-final-decision-field"].hidden = elements["review-action-type"].value !== "OVERRIDE";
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

async function handleSaveConfigurationVersion(activate) {
    const actorName = readRequiredValue(elements["admin-actor-name"], "Admin actor name is required.");
    if (!actorName) {
        return;
    }

    const payload = {
        thresholds: {
            reviewThreshold: Number(elements["admin-review-threshold-input"].value),
            rejectThreshold: Number(elements["admin-reject-threshold-input"].value)
        },
        rules: collectAdminRuleDrafts(),
        actorName,
        notes: emptyToNull(elements["admin-change-notes"].value),
        activate
    };

    setBusy(true, activate ? "Saving and activating configuration version..." : "Saving configuration draft...");

    try {
        const response = await postJson("/api/v1/fraud/admin/configurations", payload);
        applyAdminOverviewResponse(response);
        setAdminMeta(
            activate
                ? `Configuration v${response.activeConfiguration.configurationVersion} was saved and activated.`
                : "Configuration draft saved successfully."
        );
    } catch (error) {
        setAdminMeta(extractErrorMessage(error, "Could not save configuration version."), true);
    } finally {
        setBusy(false);
    }
}

async function handleActivateConfigurationVersion(configurationVersion) {
    const actorName = readRequiredValue(elements["admin-actor-name"], "Admin actor name is required.");
    if (!actorName) {
        return;
    }

    setBusy(true, `Activating configuration v${configurationVersion}...`);

    try {
        const response = await postJson(`/api/v1/fraud/admin/configurations/${configurationVersion}/activate`, {
            actorName,
            notes: emptyToNull(elements["admin-change-notes"].value)
        });
        applyAdminOverviewResponse(response);
        setAdminMeta(`Configuration v${configurationVersion} is now active.`);
    } catch (error) {
        setAdminMeta(extractErrorMessage(error, "Could not activate configuration version."), true);
    } finally {
        setBusy(false);
    }
}

async function handleSaveDecisionFlowVersion(activate) {
    const actorName = readRequiredValue(elements["admin-actor-name"], "Admin actor name is required.");
    if (!actorName) {
        return;
    }

    setBusy(true, activate ? "Saving and activating decision flow..." : "Saving decision flow version...");

    try {
        const response = await postJson("/api/v1/fraud/admin/flows", {
            definitionJson: elements["flow-definition-json"].value.trim(),
            actorName,
            notes: emptyToNull(elements["admin-change-notes"].value),
            activate
        });
        applyAdminOverviewResponse(response);
        setAdminMeta(
            activate
                ? `Decision flow ${response.activeConfiguration.flow.flowId} v${response.activeConfiguration.flow.flowVersion} is now active.`
                : "Decision flow draft saved successfully."
        );
    } catch (error) {
        setAdminMeta(extractErrorMessage(error, "Could not save decision flow version."), true);
    } finally {
        setBusy(false);
    }
}

async function handleActivateFlowVersion(flowId, flowVersion) {
    const actorName = readRequiredValue(elements["admin-actor-name"], "Admin actor name is required.");
    if (!actorName) {
        return;
    }

    setBusy(true, `Activating flow ${flowId} v${flowVersion}...`);

    try {
        const response = await postJson(`/api/v1/fraud/admin/flows/${encodeURIComponent(flowId)}/${flowVersion}/activate`, {
            actorName,
            notes: emptyToNull(elements["admin-change-notes"].value)
        });
        applyAdminOverviewResponse(response);
        setAdminMeta(`Flow ${flowId} v${flowVersion} is now active.`);
    } catch (error) {
        setAdminMeta(extractErrorMessage(error, "Could not activate flow version."), true);
    } finally {
        setBusy(false);
    }
}

async function handleSubmitReviewAction() {
    if (!state.selectedReviewTransactionId) {
        setReviewMeta("Select a pending review before submitting an action.", true);
        return;
    }

    const analystName = readRequiredValue(elements["review-analyst-name"], "Analyst name is required.");
    if (!analystName) {
        return;
    }

    const actionType = elements["review-action-type"].value;
    const payload = {
        actionType,
        finalDecision: actionType === "OVERRIDE" ? elements["override-final-decision"].value : null,
        analystName,
        analystNotes: emptyToNull(elements["review-analyst-notes"].value)
    };

    setBusy(true, `Submitting ${actionType.toLowerCase()} review action...`);

    try {
        const response = await postJson(
            `/api/v1/fraud/reviews/${encodeURIComponent(state.selectedReviewTransactionId)}/actions`,
            payload
        );
        state.selectedReviewItem = response;
        await loadManualReviewHistory(state.selectedReviewTransactionId, true);
        await Promise.all([loadManualReviewQueue(true), loadRecentDecisions()]);

        if (state.lastResponse?.transactionId === state.selectedReviewTransactionId) {
            state.lastResponse = await fetchJson(`/api/v1/fraud/decisions/${encodeURIComponent(state.selectedReviewTransactionId)}`);
            renderResult("Manual review outcome updated from persisted storage.");
        }

        elements["review-analyst-notes"].value = "";
        renderManualReviewSelection();
        renderDecisionTable();
        renderOperationalSnapshotSafe();
        setReviewMeta(`Manual review action ${actionType} was recorded successfully.`);
    } catch (error) {
        setReviewMeta(extractErrorMessage(error, "Could not submit the review action."), true);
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
            loadAdminOverview(true),
            loadManualReviewQueue(true),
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

async function loadAdminOverview(quiet) {
    state.adminOverview = await fetchJson("/api/v1/fraud/admin/overview");
    renderAdminOverview();
    if (!quiet) {
        setAdminMeta(
            `Loaded active config v${state.adminOverview.activeConfiguration.configurationVersion} and flow v${state.adminOverview.activeConfiguration.flow.flowVersion}.`
        );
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

async function loadManualReviewQueue(quiet) {
    const page = await fetchJson("/api/v1/fraud/reviews?status=PENDING&page=0&size=12");
    state.reviewQueue = page;

    const selectedFromQueue = (page.items ?? []).find(
        (item) => item.transactionId === state.selectedReviewTransactionId
    );

    if (selectedFromQueue) {
        state.selectedReviewItem = selectedFromQueue;
    } else if (!state.selectedReviewTransactionId && page.items?.length) {
        state.selectedReviewTransactionId = page.items[0].transactionId;
        state.selectedReviewItem = page.items[0];
    }

    renderManualReviewQueue();

    if (state.selectedReviewTransactionId) {
        await loadManualReviewHistory(state.selectedReviewTransactionId, true);
    } else {
        state.selectedReviewHistory = null;
        renderManualReviewSelection();
    }

    if (!quiet) {
        setReviewMeta(`${page.totalElements ?? 0} pending reviews loaded.`);
    }
}

async function loadManualReviewHistory(transactionId, quiet) {
    try {
        state.selectedReviewHistory = await fetchJson(
            `/api/v1/fraud/reviews/${encodeURIComponent(transactionId)}/history`
        );
    } catch (error) {
        state.selectedReviewHistory = {transactionId, actions: []};
        if (!quiet) {
            setReviewMeta(extractErrorMessage(error, "Could not load review history."), true);
        }
    }

    renderManualReviewSelection();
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

async function selectReviewTransaction(transactionId) {
    state.selectedReviewTransactionId = transactionId;
    const queueItem = (state.reviewQueue?.items ?? []).find((item) => item.transactionId === transactionId);
    if (queueItem) {
        state.selectedReviewItem = queueItem;
    }
    await loadManualReviewHistory(transactionId, true);
    renderManualReviewQueue();
    setReviewMeta(`Selected ${transactionId} for manual review.`);
}

function renderResult(contextMessage) {
    const response = state.lastResponse;
    if (!response) {
        return;
    }

    const eventPayload = extractEventPayload(state.lastEvent);
    const reviewThreshold = eventPayload?.reviewThreshold ?? state.config?.thresholds?.reviewThreshold ?? 40;
    const rejectThreshold = eventPayload?.rejectThreshold ?? state.config?.thresholds?.rejectThreshold ?? 70;
    const finalDecision = String(response.finalDecision ?? response.decision ?? "UNKNOWN").toUpperCase();

    elements["result-empty"].hidden = true;
    elements["result-content"].hidden = false;
    elements["inspection-context"].textContent = contextMessage;
    elements["result-transaction-id"].textContent = response.transactionId ?? "-";
    elements["result-evaluated-at"].textContent = formatDate(response.evaluatedAt);
    elements["result-latency"].textContent = `${response.evaluationTimeMs ?? "-"} ms`;
    elements["result-config"].textContent = `Config v${response.configurationVersion ?? "-"}`;
    elements["result-flow"].textContent = `${response.flowId ?? "-"} / flow v${response.flowVersion ?? "-"}`;
    elements["result-correlation-id"].textContent = state.lastHeaders?.correlationId ?? "-";
    elements["result-trace-id"].textContent = state.lastHeaders?.traceId ?? "-";
    elements["risk-score"].textContent = response.riskScore ?? 0;
    elements["score-bar-fill"].style.width = `${Math.min(Number(response.riskScore ?? 0), 100)}%`;

    elements["decision-pill"].textContent = finalDecision;
    elements["decision-pill"].className = `decision-pill ${finalDecision.toLowerCase()}`;
    elements["decision-rationale"].textContent = buildDecisionNarrative(response, reviewThreshold, rejectThreshold);

    renderReasonList(response.reasons ?? []);
    renderRuleTrace(eventPayload?.ruleEvaluations ?? []);
    renderFlowTraceCards(eventPayload?.decisionFlowTrace?.steps ?? []);
    renderEventMeta(state.lastEvent);

    elements["raw-response"].textContent = prettyJson(response);
    elements["raw-event"].textContent = state.lastEvent
        ? prettyJson(state.lastEvent)
        : "No stored event found for this transaction yet.";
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

function renderDecisionTable() {
    if (!state.decisions.length) {
        elements["decisions-body"].innerHTML = `
            <tr>
                <td colspan="6">No decisions stored yet.</td>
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
                <td>${renderDecisionBadge(decision.finalDecision ?? decision.decision)}</td>
                <td>${renderReviewStatusBadge(decision.reviewStatus)}</td>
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

function renderAdminOverview() {
    if (!state.adminOverview) {
        return;
    }

    const activeConfiguration = state.adminOverview.activeConfiguration;
    elements["admin-overview-meta"].textContent =
        `Active config v${activeConfiguration.configurationVersion} and flow ${activeConfiguration.flow.flowId} v${activeConfiguration.flow.flowVersion}`;
    elements["admin-review-threshold-input"].value = activeConfiguration.thresholds.reviewThreshold;
    elements["admin-reject-threshold-input"].value = activeConfiguration.thresholds.rejectThreshold;

    if (!elements["flow-definition-json"].value.trim()) {
        elements["flow-definition-json"].value = state.adminOverview.activeFlowDefinitionJson ?? "";
    }

    renderAdminRuleEditor(activeConfiguration.rules ?? []);
    renderConfigurationVersions(state.adminOverview.configurationVersions ?? []);
    renderFlowVersions(state.adminOverview.flowVersions ?? []);
    renderConfigurationAudits(state.adminOverview.recentAudits ?? []);
}

function renderAdminRuleEditor(rules) {
    if (!rules.length) {
        elements["admin-rule-editor"].innerHTML = "<p>No editable rules found in the active configuration.</p>";
        return;
    }

    elements["admin-rule-editor"].innerHTML = rules
        .map((rule) => `
            <article class="admin-rule-card" data-reason-code="${escapeHtml(rule.reasonCode)}">
                <div class="admin-rule-card-top">
                    <strong>${escapeHtml(rule.reasonCode)}</strong>
                    <span class="meta-pill ${rule.enabled ? "good" : "bad"}">${rule.enabled ? "Enabled" : "Disabled"}</span>
                </div>
                <div class="admin-rule-inline">
                    <label>
                        <span class="mini-label">Weight</span>
                        <input data-field="weight" type="number" min="0" value="${escapeHtml(String(rule.weight))}">
                    </label>
                    <label class="mini-toggle">
                        <input data-field="enabled" type="checkbox" ${rule.enabled ? "checked" : ""}>
                        <span>Enabled</span>
                    </label>
                </div>
                <div class="admin-rule-parameter-grid">
                    ${Object.entries(rule.parameters ?? {})
                        .map(([key, value]) => `
                            <label>
                                <span class="mini-label">${escapeHtml(formatTraceKey(key))}</span>
                                <input data-parameter-key="${escapeHtml(key)}" value="${escapeHtml(String(value))}">
                            </label>
                        `)
                        .join("")}
                </div>
            </article>
        `)
        .join("");
}

function renderConfigurationVersions(versions) {
    if (!versions.length) {
        elements["config-version-list"].innerHTML = "";
        return;
    }

    elements["config-version-list"].innerHTML = versions
        .map((version) => `
            <article class="version-card">
                <div class="version-card-top">
                    <strong>Configuration v${version.configurationVersion}</strong>
                    <span class="meta-pill ${version.active ? "good" : ""}">${version.active ? "Active" : "Saved"}</span>
                </div>
                <small>Created ${formatDate(version.createdAt)}</small>
                ${version.active ? "" : `
                    <div class="version-card-actions">
                        <button
                            class="secondary-button"
                            type="button"
                            data-activate-config-version="${version.configurationVersion}">
                            Activate Version
                        </button>
                    </div>
                `}
            </article>
        `)
        .join("");
}

function renderFlowVersions(versions) {
    if (!versions.length) {
        elements["flow-version-list"].innerHTML = "";
        return;
    }

    elements["flow-version-list"].innerHTML = versions
        .map((version) => `
            <article class="version-card">
                <div class="version-card-top">
                    <strong>${escapeHtml(version.flowId)} v${version.flowVersion}</strong>
                    <span class="meta-pill ${version.active ? "good" : ""}">${version.active ? "Active" : "Saved"}</span>
                </div>
                <small>Created ${formatDate(version.createdAt)}</small>
                ${version.active ? "" : `
                    <div class="version-card-actions">
                        <button
                            class="secondary-button"
                            type="button"
                            data-activate-flow-version="${version.flowVersion}"
                            data-flow-id="${escapeHtml(version.flowId)}">
                            Activate Version
                        </button>
                    </div>
                `}
            </article>
        `)
        .join("");
}

function renderConfigurationAudits(audits) {
    if (!audits.length) {
        elements["configuration-audit-list"].innerHTML = "";
        return;
    }

    elements["configuration-audit-list"].innerHTML = audits
        .map((audit) => `
            <article class="audit-card">
                <div class="audit-card-top">
                    <strong>${escapeHtml(audit.targetType)} - ${escapeHtml(audit.actionType)}</strong>
                    <span class="meta-pill">${escapeHtml(audit.targetIdentifier)} v${audit.targetVersion}</span>
                </div>
                <small>${escapeHtml(audit.actorName)} - ${formatDate(audit.createdAt)}</small>
                <small>${escapeHtml(audit.notes ?? "No notes provided")}</small>
                <details class="json-details">
                    <summary>Payload snapshot</summary>
                    <pre>${escapeHtml(audit.newPayload ?? "{}")}</pre>
                </details>
            </article>
        `)
        .join("");
}

function renderManualReviewQueue() {
    const items = state.reviewQueue?.items ?? [];

    if (!items.length) {
        elements["review-queue-body"].innerHTML = `
            <tr>
                <td colspan="7">No pending manual reviews right now.</td>
            </tr>
        `;
        elements["review-queue-meta"].textContent = "0 pending reviews";
        renderManualReviewSelection();
        return;
    }

    elements["review-queue-meta"].textContent = `${state.reviewQueue.totalElements ?? items.length} pending reviews`;
    elements["review-queue-body"].innerHTML = items
        .map((item) => `
            <tr class="${item.transactionId === state.selectedReviewTransactionId ? "review-row-active" : ""}">
                <td>
                    <button class="table-link" type="button" data-review-transaction-id="${escapeHtml(item.transactionId)}">
                        ${escapeHtml(item.transactionId)}
                    </button>
                </td>
                <td>${renderDecisionBadge(item.finalDecision ?? item.decision)}</td>
                <td>${renderReviewStatusBadge(item.reviewStatus)}</td>
                <td>${item.riskScore}</td>
                <td>${escapeHtml((item.reasons ?? []).join(", ") || "None")}</td>
                <td>${escapeHtml(item.analystName ?? "Unassigned")}</td>
                <td>
                    <button class="secondary-button" type="button" data-review-transaction-id="${escapeHtml(item.transactionId)}">
                        Select
                    </button>
                </td>
            </tr>
        `)
        .join("");
}

function renderManualReviewSelection() {
    const selectedItem = state.selectedReviewItem;
    const selectedHistory = state.selectedReviewHistory;
    const hasSelection = Boolean(state.selectedReviewTransactionId && selectedItem);
    const canSubmitAction = hasSelection && selectedItem.reviewStatus === "PENDING";

    elements["submit-review-action-button"].disabled = !canSubmitAction;

    if (!hasSelection) {
        elements["selected-review-transaction"].textContent = "Choose a pending review";
        elements["selected-review-summary"].textContent =
            "Pick a row from the queue to approve, reject, or override it.";
        elements["review-history-list"].innerHTML = "";
        return;
    }

    elements["selected-review-transaction"].textContent = selectedItem.transactionId;
    elements["selected-review-summary"].textContent =
        `Engine decision ${selectedItem.decision}, final ${selectedItem.finalDecision}, review status ${selectedItem.reviewStatus}, score ${selectedItem.riskScore}.`;

    renderManualReviewHistory(selectedHistory?.actions ?? []);
}

function renderManualReviewHistory(actions) {
    if (!actions.length) {
        elements["review-history-list"].innerHTML = `
            <article class="history-card">
                <strong>No analyst actions yet</strong>
                <small>This transaction has not been manually resolved.</small>
            </article>
        `;
        return;
    }

    elements["review-history-list"].innerHTML = actions
        .map((action) => `
            <article class="history-card">
                <strong>${escapeHtml(action.actionType)} -> ${escapeHtml(action.newFinalDecision)}</strong>
                <small>${escapeHtml(action.analystName)} - ${formatDate(action.createdAt)}</small>
                <small>${escapeHtml(action.analystNotes ?? "No notes provided")}</small>
            </article>
        `)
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

function renderFlowTraceCards(steps) {
    if (!steps.length) {
        elements["flow-trace-list"].innerHTML =
            '<div class="timeline-item"><strong>No flow trace available</strong><small>The stored event did not include trace steps.</small></div>';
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

    const decisionCounts = countBy(state.decisions, (decision) => decision.finalDecision ?? decision.decision);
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

function renderError(error, contextMessage) {
    elements["result-empty"].hidden = true;
    elements["result-content"].hidden = false;
    elements["inspection-context"].textContent = contextMessage;

    const message = extractErrorMessage(error, `Request failed with status ${error?.status ?? "unknown"}`);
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
    elements["flow-trace-list"].innerHTML =
        '<div class="timeline-item"><strong>Evaluation aborted</strong><small>The request failed before a full decision trace was persisted.</small></div>';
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

function collectAdminRuleDrafts() {
    return Array.from(elements["admin-rule-editor"].querySelectorAll("[data-reason-code]"))
        .map((card) => {
            const parameters = {};
            card.querySelectorAll("[data-parameter-key]").forEach((input) => {
                parameters[input.dataset.parameterKey] = input.value.trim();
            });

            return {
                reasonCode: card.dataset.reasonCode,
                enabled: card.querySelector('[data-field="enabled"]').checked,
                weight: Number(card.querySelector('[data-field="weight"]').value),
                parameters
            };
        });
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

async function postJson(url, payload) {
    const response = await fetch(url, {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        body: JSON.stringify(payload)
    });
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
    const canSubmitReviewAction = Boolean(
        state.selectedReviewTransactionId &&
        state.selectedReviewItem &&
        state.selectedReviewItem.reviewStatus === "PENDING"
    );

    [
        "evaluate-button",
        "velocity-button",
        "replay-button",
        "conflict-button",
        "refresh-dashboard-button",
        "refresh-config-button",
        "save-config-version-button",
        "save-activate-config-button",
        "save-flow-version-button",
        "save-activate-flow-button",
        "refresh-reviews-button",
        "submit-review-action-button"
    ].forEach((id) => {
        if (elements[id]) {
            elements[id].disabled = isBusy || (id === "submit-review-action-button" && !canSubmitReviewAction);
        }
    });

    if (message) {
        updateRequestMeta(message);
    }
}

function updateRequestMeta(message, isError) {
    elements["request-meta"].textContent = message;
    elements["request-meta"].classList.toggle("status-error", Boolean(isError));
    elements["request-meta"].classList.toggle("status-success", !isError);
}

function setAdminMeta(message, isError) {
    elements["admin-overview-meta"].textContent = message;
    elements["admin-overview-meta"].classList.toggle("status-error", Boolean(isError));
    elements["admin-overview-meta"].classList.toggle("status-success", !isError);
}

function setReviewMeta(message, isError) {
    elements["review-queue-meta"].textContent = message;
    elements["review-queue-meta"].classList.toggle("status-error", Boolean(isError));
    elements["review-queue-meta"].classList.toggle("status-success", !isError);
}

function applyAdminOverviewResponse(response) {
    state.adminOverview = response;
    state.config = response.activeConfiguration;
    elements["flow-definition-json"].value = response.activeFlowDefinitionJson ?? elements["flow-definition-json"].value;
    renderAdminOverview();
    renderConfiguration();
    renderOperationalSnapshotSafe();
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

    const decision = payload.decision;
    return {
        transactionId: payload.transactionId,
        configurationVersion: payload.configurationVersion,
        flowId: payload.flowId,
        flowVersion: payload.flowVersion,
        decision,
        finalDecision: decision,
        reviewStatus: decision === "REVIEW" ? "PENDING" : "NOT_REQUIRED",
        riskScore: payload.riskScore,
        reasons: payload.reasons,
        evaluatedAt: payload.evaluatedAt,
        reviewedAt: null,
        analystNotes: null,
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

function buildDecisionNarrative(response, reviewThreshold, rejectThreshold) {
    const score = Number(response.riskScore ?? 0);
    const engineDecision = String(response.decision ?? "UNKNOWN").toUpperCase();
    const finalDecision = String(response.finalDecision ?? response.decision ?? "UNKNOWN").toUpperCase();
    const reviewStatus = String(response.reviewStatus ?? "NOT_REQUIRED").toUpperCase();

    if (engineDecision === "REVIEW" && reviewStatus === "PENDING") {
        return `Score ${score} crossed the review threshold (${reviewThreshold}) but stayed below reject (${rejectThreshold}), so the transaction is waiting for analyst review.`;
    }

    if (engineDecision === "REVIEW" && reviewStatus !== "PENDING") {
        const reviewMoment = response.reviewedAt ? ` on ${formatDate(response.reviewedAt)}` : "";
        const noteText = response.analystNotes ? ` Analyst note: ${response.analystNotes}` : "";
        return `The engine routed this transaction to manual review at score ${score}. An analyst later resolved it as ${finalDecision}${reviewMoment}.${noteText}`;
    }

    if (score >= rejectThreshold) {
        return `Score ${score} crossed the reject threshold (${rejectThreshold}), so the transaction was rejected immediately.`;
    }

    if (score >= reviewThreshold) {
        return `Score ${score} crossed the review threshold (${reviewThreshold}) but stayed below reject (${rejectThreshold}), so the transaction was routed to manual review.`;
    }

    return `Score ${score} stayed below the review threshold (${reviewThreshold}), so the transaction was approved automatically.`;
}

function renderDecisionBadge(decision) {
    const label = String(decision ?? "UNKNOWN").toUpperCase();
    return `<span class="meta-pill decision-badge ${label === "APPROVE" ? "good" : label === "REVIEW" ? "warn" : "bad"}">${escapeHtml(label)}</span>`;
}

function renderReviewStatusBadge(status) {
    const label = String(status ?? "UNKNOWN").toUpperCase();
    const tone = label === "PENDING" ? "warn" : label === "NOT_REQUIRED" || label === "APPROVED" ? "good" : "bad";
    return `<span class="meta-pill decision-badge ${tone}">${escapeHtml(label)}</span>`;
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
    return String(value).replaceAll(",", ", ");
}

function prettyJson(value) {
    return JSON.stringify(value, null, 2);
}

function extractErrorMessage(error, fallback) {
    const validationSummary = error?.data?.validationErrors
        ? Object.entries(error.data.validationErrors)
            .map(([field, message]) => `${field}: ${message}`)
            .join(" | ")
        : null;

    return validationSummary || error?.data?.message || fallback;
}

function readRequiredValue(element, message) {
    const value = element.value.trim();
    if (!value) {
        updateRequestMeta(message, true);
        return null;
    }
    return value;
}

function emptyToNull(value) {
    const trimmed = String(value ?? "").trim();
    return trimmed ? trimmed : null;
}

function escapeHtml(value) {
    return String(value)
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll("\"", "&quot;")
        .replaceAll("'", "&#39;");
}
