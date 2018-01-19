import { Injectable } from "@angular/core";
import * as Admob from "nativescript-admob";

const maxCounter: number = 5;
const isTesting = false;

@Injectable()
export class AdmobService {
  private androidBannerId: string = "ca-app-pub-3404124523122953/8908503623";
  private androidInterstitialId: string = "ca-app-pub-3404124523122953/2861970023";
  private iosBannerId: string = "ca-app-pub-RRRR/TTTT";
  private iosInterstitialId: string = "ca-app-pub-GGGG/HHHH";

  private counter = 0;

  public constructor() {}

  public createBanner() {
    Admob.createBanner({
      testing: isTesting,
      size: Admob.AD_SIZE.SMART_BANNER,
      iosBannerId: this.iosBannerId,
      androidBannerId: this.androidBannerId,
      iosTestDeviceIds: ["yourTestDeviceUDIDs"],
      margins: {
        bottom: 0
      }
    }).then(
      function() {
        console.log("admob createBanner done");
      },
      function(error) {
        console.log("admob createBanner error: " + error);
      }
    );
  }

  public hideBanner() {
    Admob.hideBanner().then(
      function() {
        console.log("admob hideBanner done");
      },
      function(error) {
        console.log("admob hideBanner error: " + error);
      }
    );
  }

  public createInterstitial() {
    this.counter = (this.counter + 1) % maxCounter;
    if (this.counter == 0) {
      Admob.createInterstitial({
        testing: isTesting,
        iosInterstitialId: this.iosInterstitialId,
        androidInterstitialId: this.androidInterstitialId,
        iosTestDeviceIds: ["yourTestDeviceUDIDs"]
      }).then(
        function() {
          console.log("admob createInterstitial done");
        },
        function(error) {
          console.log("admob createInterstitial error: " + error);
        }
      );
    }
  }
}
