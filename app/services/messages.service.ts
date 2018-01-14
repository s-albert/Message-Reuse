import { Injectable } from "@angular/core";

import { Message } from "./message";
import { ObservableArray } from "tns-core-modules/data/observable-array/observable-array";
import {
    getBoolean,
    setBoolean,
    getNumber,
    setNumber,
    getString,
    setString,
    hasKey,
    remove,
    clear
} from "application-settings";

@Injectable()
export class MessagesService {
    private messages: Message[];
    private sampleMessages: Message[] = new Array<Message>(
        {title:'', text:'>>> Swipe left to edit or delete messages. Swipe right to share messages. <<<'},
        {title:'Sample', text:'Is is #TIME. Sorry, I am late, but will be there soon...'});

    getMessages(): Message[] {
        if (this.messages == null || this.messages.length == 0) {
            let s: string = getString("messages",
                JSON.stringify(this.sampleMessages));
            this.messages = JSON.parse(s);
        }
        return this.messages;
    }

    getMessage(index: number): Message {
        if (index >= this.messages.length)
        {
            throw new Error("index out of Messages array: " + index);
        }
        return this.messages[index];
    }

    addMessage(message: Message): void {
        this.messages.push(message);
        this.saveMessages();
    }

    deleteMessage(index: number): void {
        if (index >= this.messages.length)
        {
            throw new Error("index out of Messages array: " + index);
        }
        
        this.messages.splice(index, 1);
        this.saveMessages();
    }

    exchangeMessages(index1: number, index2: number): Message[]
    {
        let help = this.messages[index2];
        this.messages[index2] = this.messages[index1];
        this.messages[index1] = help;
        this.saveMessages();
        return this.messages;
    }

    saveMessages(): void {
            setString("messages", JSON.stringify(this.messages));
        }
    }
