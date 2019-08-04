"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
var core_1 = require("@angular/core");
var admob_service_1 = require("./services/admob.service");
var AppComponent = (function () {
    function AppComponent(admobService) {
        this.admobService = admobService;
    }
    AppComponent.prototype.ngAfterViewInit = function () {
        var _this = this;
        console.log("ngAfterViewInit");
        setTimeout(function () {
            _this.admobService.createBanner();
        }, 1000);
    };
    AppComponent = __decorate([
        core_1.Component({
            selector: "ns-app",
            templateUrl: "app.component.html",
            styleUrls: ["app.component.css"]
        }),
        __metadata("design:paramtypes", [admob_service_1.AdmobService])
    ], AppComponent);
    return AppComponent;
}());
exports.AppComponent = AppComponent;
