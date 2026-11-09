local current = redis.call(
    'GET',
    KEYS[1]
)

if not current then
    return 0
end

local session = cjson.decode(current)

if session['sessionId'] ~= ARGV[1] then
    return -1
end

redis.call(
    'DEL',
    KEYS[1]
)

return 1