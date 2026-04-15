-- CC: Terminals - run a program on a terminal peripheral

local function printUsage()
    local programName = arg[0] or fs.getName(shell.getRunningProgram())
    print("Usage:")
    print("  " .. programName .. " <name> <program> <arguments>")
end

local tArgs = { ... }
if #tArgs < 2 then
    printUsage()
    return
end

local sName = tArgs[1]
if peripheral.getType(sName) ~= "terminal" then
    print("No terminal named " .. sName)
    return
end

local sProgram = tArgs[2]
local sPath = shell.resolveProgram(sProgram)
if sPath == nil then
    print("No such program: " .. sProgram)
    return
end

print("Running " .. sProgram .. " on terminal " .. sName)

local terminal = peripheral.wrap(sName)
local previousTerm = term.redirect(terminal)

local co = coroutine.create(function()
    (shell.execute or shell.run)(sProgram, table.unpack(tArgs, 3))
end)

local function resume(...)
    local ok, param = coroutine.resume(co, ...)
    if not ok then
        printError(param)
    end
    return param
end

-- Map terminal_* events to standard events so programs work unmodified.
local eventMap = {
    terminal_mouse_click  = "mouse_click",
    terminal_mouse_up     = "mouse_up",
    terminal_mouse_drag   = "mouse_drag",
    terminal_mouse_scroll = "mouse_scroll",
    terminal_key          = "key",
    terminal_key_up       = "key_up",
    terminal_char         = "char",
    terminal_paste        = "paste",
}

local ok, param = pcall(function()
    local sFilter = resume()
    while coroutine.status(co) ~= "dead" do
        local tEvent = table.pack(os.pullEventRaw())
        local mapped = eventMap[tEvent[1]]

        if mapped and tEvent[2] == sName then
            -- Translate terminal_* event: strip the side arg and rename
            if sFilter == nil or sFilter == mapped then
                sFilter = resume(mapped, table.unpack(tEvent, 3, tEvent.n))
            end
        elseif not mapped and (sFilter == nil or tEvent[1] == sFilter or tEvent[1] == "terminate") then
            sFilter = resume(table.unpack(tEvent, 1, tEvent.n))
        end
    end
end)

term.redirect(previousTerm)
if not ok then
    printError(param)
end
