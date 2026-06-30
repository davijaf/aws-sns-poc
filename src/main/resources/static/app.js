const publishButton = document.getElementById('publishButton');
const resetButton = document.getElementById('resetButton');
const authorInput = document.getElementById('author');
const eventTypeInput = document.getElementById('eventType');
const messageInput = document.getElementById('message');
const publishResult = document.getElementById('publishResult');
const topicArn = document.getElementById('topicArn');
const region = document.getElementById('region');
const lastMessageId = document.getElementById('lastMessageId');
const sentAttributes = document.getElementById('sentAttributes');
const emailSubscribers = document.getElementById('emailSubscribers');
const httpSubscriberEndpoint = document.getElementById('httpSubscriberEndpoint');
const subscriberStatus = document.getElementById('subscriberStatus');
const receivedMessages = document.getElementById('receivedMessages');
const timeline = document.getElementById('timeline');

publishButton.addEventListener('click', publishMessage);
resetButton.addEventListener('click', resetDemo);

async function publishMessage() {
    publishButton.disabled = true;
    publishResult.className = 'result-card';
    publishResult.innerHTML = '<span class="muted">Publicando no SNS...</span>';

    try {
        const response = await fetch('/api/publish', {
            method: 'POST',
            headers: {'Content-Type': 'application/json'},
            body: JSON.stringify({
                author: authorInput.value,
                eventType: eventTypeInput.value,
                message: messageInput.value
            })
        });
        const data = await response.json();
        if (!response.ok || !data.success) {
            throw new Error(data.error || 'Falha ao publicar no SNS');
        }
        publishResult.className = 'result-card success';
        publishResult.innerHTML = `
            <strong class="success-text">Publicação aceita pelo SNS</strong>
            <code>MessageId: ${escapeHtml(data.messageId)}\nHTTP: 200\nHorário: ${formatDate(data.publishedAt)}</code>
        `;
        await loadState();
    } catch (error) {
        publishResult.className = 'result-card error';
        publishResult.innerHTML = `<strong class="error-text">Erro ao publicar</strong><code>${escapeHtml(error.message)}</code>`;
    } finally {
        publishButton.disabled = false;
    }
}

async function resetDemo() {
    resetButton.disabled = true;
    try {
        await fetch('/api/reset', {method: 'POST'});
        await loadState();
    } finally {
        resetButton.disabled = false;
    }
}

async function loadState() {
    try {
        const response = await fetch('/api/state');
        const state = await response.json();
        renderTopic(state);
        renderSubscriber(state.receivedMessages || []);
        renderTimeline(state.timeline || []);
    } catch (error) {
        console.error(error);
    }
}

function renderTopic(state) {
    topicArn.textContent = state.topicArn || 'SNS_TOPIC_ARN não configurado';
    region.textContent = state.region || '-';
    httpSubscriberEndpoint.textContent = state.httpSubscriberEndpoint || '/sns/subscriber';
    const emails = state.emailSubscribers || [];
    emailSubscribers.innerHTML = emails.length === 0
        ? 'Nenhum e-mail confirmado no tópico.'
        : emails.map(email => `<span class="email-chip">${escapeHtml(email)}</span>`).join('');

    if (state.lastPublish && state.lastPublish.success) {
        lastMessageId.textContent = state.lastPublish.messageId;
        sentAttributes.className = 'kv-list';
        sentAttributes.innerHTML = renderKeyValues(state.lastPublish.attributes || {});
    } else if (state.lastPublish && !state.lastPublish.success) {
        lastMessageId.textContent = 'Falha na publicação';
        sentAttributes.className = 'kv-list empty';
        sentAttributes.textContent = state.lastPublish.error || 'Erro desconhecido';
    } else {
        lastMessageId.textContent = 'Nenhuma publicação ainda';
        sentAttributes.className = 'kv-list empty';
        sentAttributes.textContent = 'Aguardando publicação...';
    }
}

function renderSubscriber(messages) {
    if (messages.length === 0) {
        subscriberStatus.className = 'status-card waiting';
        subscriberStatus.textContent = 'Nenhuma notificação recebida ainda.';
        receivedMessages.innerHTML = '';
        return;
    }

    subscriberStatus.className = 'status-card success';
    subscriberStatus.textContent = `${messages.length} notificação(ões) recebida(s) do SNS nesta execução.`;
    receivedMessages.innerHTML = messages.map((message, index) => renderReceivedMessage(message, index)).join('');

    document.querySelectorAll('[data-toggle-json]').forEach(button => {
        button.addEventListener('click', () => {
            const target = document.getElementById(button.dataset.toggleJson);
            target.classList.toggle('open');
            button.textContent = target.classList.contains('open') ? 'Ocultar JSON bruto' : 'Ver JSON bruto recebido do SNS';
        });
    });
}

function renderReceivedMessage(message, index) {
    const metadata = {
        Type: message.type,
        MessageId: message.messageId,
        TopicArn: message.topicArn,
        Timestamp: message.timestamp,
        Subject: message.subject,
        SignatureVersion: message.signatureVersion,
        SigningCertURL: message.signingCertUrl,
        UnsubscribeURL: message.unsubscribeUrl,
        ReceivedAtLocal: formatDate(message.receivedAt)
    };

    return `
        <article class="message-card">
            <h3>Notification recebida do SNS</h3>
            <div class="message-content">${formatMessageBody(message.message)}</div>
            <h3>Envelope técnico SNS</h3>
            <div class="kv-list">${renderKeyValues(metadata)}</div>
            <h3 style="margin-top: 14px;">MessageAttributes</h3>
            <div class="kv-list">${renderAttributeObjects(message.messageAttributes || {})}</div>
            <button class="details-toggle" data-toggle-json="raw-${index}">Ver JSON bruto recebido do SNS</button>
            <pre class="raw-json" id="raw-${index}"><code>${escapeHtml(message.rawJson || '{}')}</code></pre>
        </article>
    `;
}

function renderMessageBody(message) {
    if (!message) return '-';
    try {
        return JSON.stringify(JSON.parse(message), null, 2);
    } catch (_) {
        return message;
    }
}

function formatMessageBody(message) {
    return `<code>${escapeHtml(renderMessageBody(message))}</code>`;
}

function renderAttributeObjects(attributes) {
    const normalized = {};
    Object.entries(attributes).forEach(([key, value]) => {
        if (value && typeof value === 'object') {
            normalized[key] = value.Value || value.StringValue || JSON.stringify(value);
        } else {
            normalized[key] = value;
        }
    });
    return renderKeyValues(normalized);
}

function renderKeyValues(values) {
    const entries = Object.entries(values).filter(([, value]) => value !== null && value !== undefined && value !== '');
    if (entries.length === 0) return '<span class="muted">Nenhum atributo recebido.</span>';
    return entries.map(([key, value]) => `
        <div class="kv-item">
            <span>${escapeHtml(key)}</span>
            <span>${escapeHtml(String(value))}</span>
        </div>
    `).join('');
}

function renderTimeline(events) {
    if (events.length === 0) {
        timeline.innerHTML = '<div class="timeline-item"><span class="timeline-time">-</span><span class="timeline-stage">Sistema</span><div><div class="timeline-title">Aguardando interação</div><div class="timeline-detail">Publique uma mensagem para ver a jornada técnica.</div></div></div>';
        return;
    }

    timeline.innerHTML = events.map(event => `
        <div class="timeline-item">
            <span class="timeline-time">${formatTime(event.at)}</span>
            <span class="timeline-stage">${escapeHtml(event.stage)}</span>
            <div>
                <div class="timeline-title">${escapeHtml(event.title)}</div>
                <div class="timeline-detail">${escapeHtml(event.detail || '')}</div>
            </div>
        </div>
    `).join('');
}

function formatDate(value) {
    if (!value) return '-';
    return new Date(value).toLocaleString('pt-BR');
}

function formatTime(value) {
    if (!value) return '-';
    return new Date(value).toLocaleTimeString('pt-BR');
}

function escapeHtml(value) {
    return String(value)
        .replaceAll('&', '&amp;')
        .replaceAll('<', '&lt;')
        .replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;')
        .replaceAll("'", '&#039;');
}

loadState();
setInterval(loadState, 1500);
