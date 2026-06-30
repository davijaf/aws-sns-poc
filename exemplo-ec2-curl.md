# Testes reais na EC2 — Serviço SNS (`class06_task01`)

Comandos `curl` **prontos para copiar e colar**, apontando direto para a instância
`ec2-class01` (Ohio / us-east-2) onde o serviço `class06-task01.service` está rodando
na porta **8080**. Cada bloco traz a **saída real** obtida em 2026-06-29.

> ⚠️ **IP público é efêmero** — muda se a instância for parada/ligada.
> No momento deste doc: **`203.0.113.10`**. Para conferir/atualizar o IP atual:
> ```bash
> aws ec2 describe-instances --instance-ids i-0123456789abcdef0 --region us-east-2 \
>   --query "Reservations[].Instances[].PublicIpAddress" --output text
> ```

Variáveis usadas nos exemplos:

```bash
EC2=http://203.0.113.10:8080
TOPIC="arn:aws:sns:us-east-2:123456789012:AWS-CLASS-SNS"
```

---

## 1. Health check

```bash
curl -s "$EC2/actuator/health"
```
Saída real:
```
{"status":"UP"}
```

---

## 2. Publicar no topic — `POST /sns/publish`

```bash
curl -s -X POST "$EC2/sns/publish" \
  --data-urlencode "message=Teste real na EC2 ec2-class01 (Ohio) via curl" -G
```
Saída real:
```
Mensagem publicada. ID: 11401ff3-5f78-5fc9-b6bd-7d4fa5199865
```

---

## 3. Inscrever e-mail — `POST /sns/subscribe`

```bash
curl -s -X POST "$EC2/sns/subscribe" \
  --data-urlencode "email=aluno@exemplo.com" -G
```
Saída real:
```
Inscrição criada. ARN: pending confirmation (verifique seu email e clique em 'Confirm subscription')
```

> Após rodar, a AWS envia um e-mail de confirmação. A inscrição fica
> `PendingConfirmation` até você clicar em **Confirm subscription**. Só depois
> disso os `publish` (passo 2) passam a chegar na sua caixa de entrada.

Conferir o status da inscrição:
```bash
aws sns list-subscriptions-by-topic --topic-arn "$TOPIC" --region us-east-2 \
  --query "Subscriptions[].{Protocol:Protocol,Endpoint:Endpoint,Arn:SubscriptionArn}" --output table
```
Saída real (antes de confirmar):
```
-----------------------------------------------------------
|                ListSubscriptionsByTopic                 |
+---------------------+-----------+-----------------------+
|      Endpoint       | Protocol  |        Arn            |
+---------------------+-----------+-----------------------+
|  aluno@exemplo.com |  email    |  PendingConfirmation  |
+---------------------+-----------+-----------------------+
```

---

## 4. Receiver (notificação simulada) — `POST /sns/receiver`

Normalmente quem chama é a própria AWS. Para simular um `Notification` e ver o
`SnsReceiverController` processando:

```bash
curl -s -X POST "$EC2/sns/receiver" -H "Content-Type: text/plain" \
  -d '{"Type":"Notification","MessageId":"sim-001","TopicArn":"'"$TOPIC"'","Message":"mensagem simulada","Timestamp":"2026-06-29T00:00:00.000Z"}'
```
Saída real:
```
Notification processed:
```

---

## 5. Enviar SMS — `POST /sns/sms`

```bash
curl -s -X POST "$EC2/sns/sms" \
  --data-urlencode "phoneNumber=+5562999999999" \
  --data-urlencode "message=SMS de teste via AWS SNS - lab class06_task01 (Java Elite)" -G
```
Saída real:
```
SMS enviado. ID: 59ecbb46-2fba-58a6-ac21-d9fad2003348
```

> Conta em **sandbox de SMS** (us-east-2): só entrega para números **verificados**.
> O `+5562999999999` foi verificado (`create-sms-sandbox-phone-number` → OTP no
> celular → `verify-sms-sandbox-phone-number`), por isso a entrega ocorre de fato.
> Para outro número: verifique-o antes, ou solicite saída do sandbox (produção) —
> destino Brasil ainda exige número de origem registrado.

---

## Operar o serviço na EC2

```bash
# acessar a instância
ssh -i ~/Downloads/class01-ec2.pem ubuntu@203.0.113.10

# status / logs / restart
sudo systemctl status class06-task01.service
sudo journalctl -u class06-task01.service -f
sudo systemctl restart class06-task01.service
```

## Fluxo completo end-to-end (receber a mensagem no e-mail)

```bash
EC2=http://203.0.113.10:8080
# 1. inscrever
curl -s -X POST "$EC2/sns/subscribe" --data-urlencode "email=aluno@exemplo.com" -G
# 2. abrir o e-mail da AWS e clicar em "Confirm subscription"
# 3. publicar — agora chega na caixa de entrada
curl -s -X POST "$EC2/sns/publish" --data-urlencode "message=Chegou no e-mail!" -G
```
