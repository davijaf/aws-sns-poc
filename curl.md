# Testes de exemplo — Serviço SNS (`class06_task01`)

Comandos `curl` para exercitar os endpoints do serviço SNS deste lab.

Os endpoints usam `@RequestParam`, então os parâmetros vão na query string
(`-G --data-urlencode` cuida de espaços e acentos com segurança).

## Base URL

Escolha o alvo definindo `BASE`:

```bash
# Local (app rodando na sua máquina: mvn spring-boot:run ou java -jar)
BASE=http://localhost:8080

# EC2 Ohio (ec2-class01 / us-east-2) — serviço systemd class06-task01 na porta 8080
BASE=http://203.0.113.10:8080
```

> ⚠️ O IP público da EC2 é **efêmero**: muda toda vez que a instância é parada/ligada.
> Para descobrir o IP atual:
> ```bash
> aws ec2 describe-instances --instance-ids i-0123456789abcdef0 --region us-east-2 \
>   --query "Reservations[].Instances[].PublicIpAddress" --output text
> ```

Topic configurado (`application.properties` → `sns.topic-arn`):
`arn:aws:sns:us-east-2:123456789012:AWS-CLASS-SNS`

---

## 1. Health check

```bash
curl "$BASE/actuator/health"
```
Esperado: `{"status":"UP"}`

---

## 2. Publicar mensagem no topic — `POST /sns/publish`

```bash
curl -X POST "$BASE/sns/publish" \
  --data-urlencode "message=Olá da AWS Class — teste de SNS" -G
```
Esperado: `Mensagem publicada. ID: <messageId>` (HTTP 200).

> Sem assinantes confirmados no topic, a mensagem é publicada mas não chega a
> nenhum destino visível. Use o passo 3 para receber de fato.

---

## 3. Inscrever um e-mail — `POST /sns/subscribe`

```bash
curl -X POST "$BASE/sns/subscribe" \
  --data-urlencode "email=aluno@exemplo.com" -G
```
Esperado: `Inscrição criada. ARN: ... (verifique seu email e clique em 'Confirm subscription')`.

> A AWS envia um e-mail de **confirmação**. Só depois de clicar em
> *Confirm subscription* é que os `publish` seguintes chegam na caixa de entrada.

---

## 4. Inscrever um endpoint HTTP/HTTPS — `POST /sns/subscribe-app`

```bash
curl -X POST "$BASE/sns/subscribe-app" \
  --data-urlencode "endpointUrl=https://seu-dominio-publico/sns/receiver" -G
```
Esperado: `Inscrição criada. ARN: ...`

> O endpoint precisa ser **publicamente acessível**. A AWS faz um POST de
> `SubscriptionConfirmation` no `/sns/receiver`, que o `SnsReceiverController`
> confirma automaticamente; depois, as notificações chegam como `Notification`.

---

## 5. Enviar SMS — `POST /sns/sms`

```bash
curl -X POST "$BASE/sns/sms" \
  --data-urlencode "phoneNumber=+5561999999999" \
  --data-urlencode "message=Teste de SMS via SNS" -G
```
Esperado: `SMS enviado. ID: <messageId>`

> Requer sair do **sandbox de SMS** do SNS (ou número verificado no sandbox) e
> pode ter custo. Em conta nova o envio para números não verificados é bloqueado.

---

## 6. Receiver (chamado pela AWS) — `POST /sns/receiver`

Normalmente é a AWS quem chama. Para simular uma notificação manualmente:

```bash
curl -X POST "$BASE/sns/receiver" \
  -H "Content-Type: text/plain" \
  -d '{"Type":"Notification","MessageId":"teste-123","TopicArn":"arn:aws:sns:us-east-2:123456789012:AWS-CLASS-SNS","Message":"mensagem de teste","Timestamp":"2026-06-29T00:00:00.000Z"}'
```
Esperado: `Notification processed:` (veja o log do app para o conteúdo recebido).

---

## Operar o serviço na EC2 (systemd)

```bash
# acesso à instância
ssh -i ~/Downloads/class01-ec2.pem ubuntu@203.0.113.10

# status / logs / restart do serviço
sudo systemctl status class06-task01.service
sudo journalctl -u class06-task01.service -f
sudo systemctl restart class06-task01.service
```
