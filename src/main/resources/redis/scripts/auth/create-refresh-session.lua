local prefix = ARGV[1]
local sid = ARGV[2]
local ttl = tonumber(ARGV[4])
local maxSessions = tonumber(ARGV[6])

for _, member in ipairs(redis.call('ZRANGE', KEYS[1], 0, -1)) do
    if redis.call('EXISTS', prefix .. member) == 0 then
        redis.call('ZREM', KEYS[1], member)
    end
end

local evicted = {}
local excess = redis.call('ZCARD', KEYS[1]) - maxSessions + 1

if excess > 0 then
    for _, member in ipairs(redis.call('ZRANGE', KEYS[1], 0, excess - 1)) do
        redis.call('DEL', prefix .. member)
        redis.call('ZREM', KEYS[1], member)
        table.insert(evicted, member)
    end
end

redis.call('SET', prefix .. sid, ARGV[3], 'PX', ttl)
redis.call('ZADD', KEYS[1], ARGV[5], sid)

if redis.call('PTTL', KEYS[1]) < ttl then
    redis.call('PEXPIRE', KEYS[1], ttl)
end

return evicted
