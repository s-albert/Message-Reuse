import { Component, AfterViewInit } from "@angular/core";
import { AdmobService } from "./services/admob.service";

@Component({
    selector: "ns-app",
    templateUrl: "app.component.html",
    styleUrls: ["app.component.css"]
})

export class AppComponent implements AfterViewInit {

    ngAfterViewInit(): void {
        console.log("ngAfterViewInit");
        setTimeout(() => {
            this.admobService.createBanner();
        }, 1000);
    }

    constructor(
        private admobService: AdmobService) {
    }
}
