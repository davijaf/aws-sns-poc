```bash
curl -s http://203.0.113.10:8080/health

curl -s http://203.0.113.10:8080/actuator/health

curl -s -X POST "http://203.0.113.10:8080/sns/publish" --data-urlencode "message=Teste de publicacao no SNS Davi Jose" -G

curl -s -X POST "http://203.0.113.10:8080/sns/subscribe" --data-urlencode "email=professor@exemplo.com" -G

curl -s -X POST "http://203.0.113.10:8080/sns/subscribe-app" --data-urlencode "endpointUrl=http://203.0.113.10:8080/sns/receiver" -G

curl -s -X POST "http://203.0.113.10:8080/sns/sms" --data-urlencode "phoneNumber=+5562999999999" --data-urlencode "message=Teste de SMS via SNS Davi Jose" -G

curl -s -X POST "http://203.0.113.10:8080/sns/receiver" -H "Content-Type: text/plain" -d '{"Type":"Notification","MessageId":"sim-001","TopicArn":"arn:aws:sns:us-east-2:123456789012:AWS-CLASS-SNS","Message":"mensagem simulada","Timestamp":"2026-06-29T00:00:00.000Z"}'
```
