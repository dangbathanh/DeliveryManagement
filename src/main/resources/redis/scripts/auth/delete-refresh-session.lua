local current = redis.call('GET', KEYS[1])

if not current then
    redis.call('ZREM', KEYS[2], ARGV[1])
    return 0
end

if ARGV[2] ~= '' then
    local session = cjson.decode(current)

    if session['jti'] ~= ARGV[2] then
        return 0
    end
end

redis.call('DEL', KEYS[1])
redis.call('ZREM', KEYS[2], ARGV[1])

return 1
