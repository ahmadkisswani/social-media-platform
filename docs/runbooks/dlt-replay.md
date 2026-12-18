# Runbook: inspect and replay dead-letter messages

A message lands in a dead-letter topic (`<topic>.DLT`) when a consumer failed on it after its retries, or at once when the message was invalid. Nothing is lost: it waits there until someone looks.

| Dead-letter topic | Written by | Original topic |
| --- | --- | --- |
| `post-created.DLT` | feed-service, notification-service | `post-created` |
| `user-followed.DLT` | notification-service | `user-followed` |
| `user-registered.DLT` | user-service | `user-registered` |

The commands below run inside the Kafka container: `docker compose exec kafka bash`.

## 1. See what is there

```bash
kafka-console-consumer --bootstrap-server localhost:9092 \
  --topic post-created.DLT --from-beginning --timeout-ms 10000 \
  --property print.key=true --property print.headers=true
```

The headers tell you why each message failed:

- `kafka_dlt-exception-fqcn`: the exception type;
- `kafka_dlt-exception-message`: what went wrong;
- `kafka_dlt-original-offset`: where it came from.

## 2. Decide

- **Invalid message** (`InvalidEventException`, or a deserialization error): do not replay. Fix the producer, then note the event ids you are dropping.
- **Temporary failure** (a service or the database was down): fix the cause, then replay.

## 3. Replay

Consumers ignore an `eventId` they have already applied, so replaying is safe even if some messages did get through.

```bash
# Copy the dead letters (key and value) back to the original topic.
kafka-console-consumer --bootstrap-server localhost:9092 \
  --topic post-created.DLT --from-beginning --timeout-ms 10000 \
  --property print.key=true --property key.separator='|' > /tmp/replay.txt

kafka-console-producer --bootstrap-server localhost:9092 \
  --topic post-created --property parse.key=true --property key.separator='|' < /tmp/replay.txt
```

Then check the consumer's logs for `handled` and `Duplicate ... skipped` lines.

## 4. Afterwards

Dead-letter topics keep messages for 14 days. To stop a replayed message from showing up again the next time you read the topic, note its offset, or read it with a fresh consumer group (`--group dlt-review-<date>`).
