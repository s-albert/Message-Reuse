import { Component, OnInit } from "@angular/core";
import { ActivatedRoute } from "@angular/router";

import { Message } from "./message";
import { MessagesService } from "./messages.service";
import { RouterExtensions } from "nativescript-angular/router";

@Component({
    selector: "ns-details",
    moduleId: module.id,
    templateUrl: "./message-detail.component.html",
    styleUrls: ["./message-detail.component.css"]
})
export class MessageDetailComponent implements OnInit {
    item: Message;
    index: number = -1;
    itemBackup = new Message();

    constructor(
        private messageService: MessagesService,
        private route: ActivatedRoute,
        private routerExtensions: RouterExtensions
    ) {
    }

    ngOnInit(): void {
        const param = this.route.snapshot.params["id"];
        console.log("Parameter: " + param);
        if (param == 'new') {
            this.item = new Message();
        }
        else {
            this.index = +param;
            this.item = this.messageService.getMessage(this.index);
            console.log("title: " + this.item.title + " / text: " + this.item.text);
        }

        this.itemBackup.title = this.item.title;
        this.itemBackup.text = this.item.text;
    }

    public goBack() {
        if (this.index == -1)
            this.messageService.addMessage(this.item);
        else
            this.messageService.saveMessages();
        this.routerExtensions.backToPreviousPage();
    }

    public undo() {
        this.item.title = this.itemBackup.title;
        this.item.text = this.itemBackup.text;

        console.log("undone title: " + this.item.title + " / text: " + this.item.text);
    }
}