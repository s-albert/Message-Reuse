"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
var core_1 = require("@angular/core");
var application_settings_1 = require("application-settings");
var MessagesService = (function () {
    function MessagesService() {
        this.sampleMessages = new Array({ title: '', text: '>>> Swipe left to edit or delete messages. Swipe right to share messages. <<<' }, { title: 'Sample', text: 'Is is #TIME. Sorry, I am late, but will be there soon...' });
    }
    MessagesService.prototype.getMessages = function () {
        if (this.messages == null || this.messages.length == 0) {
            var s = application_settings_1.getString("messages", JSON.stringify(this.sampleMessages));
            this.messages = JSON.parse(s);
        }
        return this.messages;
    };
    MessagesService.prototype.getMessage = function (index) {
        if (index >= this.messages.length) {
            throw new Error("index out of Messages array: " + index);
        }
        return this.messages[index];
    };
    MessagesService.prototype.addMessage = function (message) {
        this.messages.push(message);
        this.saveMessages();
    };
    MessagesService.prototype.deleteMessage = function (index) {
        if (index >= this.messages.length) {
            throw new Error("index out of Messages array: " + index);
        }
        this.messages.splice(index, 1);
        this.saveMessages();
    };
    MessagesService.prototype.exchangeMessages = function (index1, index2) {
        var help = this.messages[index2];
        this.messages[index2] = this.messages[index1];
        this.messages[index1] = help;
        this.saveMessages();
        return this.messages;
    };
    MessagesService.prototype.saveMessages = function () {
        application_settings_1.setString("messages", JSON.stringify(this.messages));
    };
    MessagesService = __decorate([
        core_1.Injectable()
    ], MessagesService);
    return MessagesService;
}());
exports.MessagesService = MessagesService;
