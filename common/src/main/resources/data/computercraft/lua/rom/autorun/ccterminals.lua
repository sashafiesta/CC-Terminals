local completion = require "cc.shell.completion"

shell.setCompletionFunction("rom/programs/terminal.lua", completion.build(
    completion.peripheral,
    function(shell, text, previous)
        return completion.programWithArgs(shell, text, previous, 3)
    end,
    {
        function(shell, text, previous)
            return completion.programWithArgs(shell, text, previous, 3)
        end,
        many = true,
    }
))
