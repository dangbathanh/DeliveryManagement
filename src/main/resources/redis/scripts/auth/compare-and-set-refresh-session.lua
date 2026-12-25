local current = redis.call('GET', KEYS[1])

if not current then
    return 0
end

local session = cjson.decode(current)

if session['jti'] ~= ARGV[1] then
    return -1
end

local ttl = tonumber(ARGV[3])

redis.call('SET', KEYS[1], ARGV[2], 'PX', ttl)
redis.call('ZADD', KEYS[2], ARGV[4], ARGV[5])

if redis.call('PTTL', KEYS[2]) < ttl then
    redis.call('PEXPIRE', KEYS[2], ttl)
end

return 1
