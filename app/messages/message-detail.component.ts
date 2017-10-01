import { Component, OnInit } from "@angular/core";
import { ActivatedRoute } from "@angular/router";

import { Message } from "./message";
import { MessagesService } from "./messages.service";
import { RouterExtensions } from "nativescript-angular/router";

@Component({
    selector: "ns-details",
    moduleId: module.id,
    templateUrl: "./message-detail.component.html",
})
export class MessageDetailComponent implements OnInit {
    item: Message;
    index: number = -1;

    constructor(
        private messageService: MessagesService,
        private route: ActivatedRoute,
        private routerExtensions: RouterExtensions
    ) { }

    ngOnInit(): void {
        const param = this.route.snapshot.params["id"];
        console.log("Parameter: " + param);
        if (param == 'new') {
            this.item = new Message();
        }
        else {
            this.index = +param;
            this.item = this.messageService.getMessage(this.index);
        }
    }

    public goBack() {
        if (this.index == -1)
            this.messageService.addMessage(this.item);
        else
            this.messageService.saveMessages();
        this.routerExtensions.backToPreviousPage();
    }

    public undo() {
        if (this.index == -1)
            this.item = new Message();
        else
            this.item = this.messageService.getMessage(this.index);
    }
}